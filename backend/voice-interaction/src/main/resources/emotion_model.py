"""
语音情感识别模型
用于训练和评估情感识别模型，计算性能指标
"""

import os
import sys
import numpy as np
import pandas as pd
import librosa
from pathlib import Path
from sklearn.model_selection import train_test_split
from sklearn.model_selection import StratifiedKFold
from sklearn.preprocessing import LabelEncoder
from sklearn.utils.class_weight import compute_class_weight
from sklearn.metrics import (
    confusion_matrix, accuracy_score, precision_score,
    recall_score, f1_score, classification_report, balanced_accuracy_score
)
import tensorflow as tf
from tensorflow.keras.utils import to_categorical
from tensorflow.keras.callbacks import EarlyStopping, ReduceLROnPlateau
import warnings
import json
import time

warnings.filterwarnings("ignore")


class EmotionRecognitionModel:
    """语音情感识别模型类"""
    
    def __init__(self, model_path=None, data_dir=None, feature_mode='logmel_2d', model_variant='cnn2d'):
        """
        初始化模型
        
        Args:
            model_path: 预训练模型路径
            data_dir: 训练数据目录
        """
        self.model = None
        self.label_encoder = None
        self.model_path = model_path
        self.data_dir = data_dir
        self.feature_mode = 'logmel_2d'
        self.model_variant = 'cnn2d'
        self.x_train = None
        self.x_test = None
        self.y_train = None
        self.y_test = None
        self.y_train_raw = None
        self.y_test_raw = None
        self.y_train_idx = None
        self.y_test_idx = None
        self.predictions = None
        self.metrics = {}
        self.train_history = None
        self.scaler = None
        self.feature_mean = None
        self.feature_std = None
        self.device_info = self._configure_runtime_device()

    def _configure_runtime_device(self):
        """
        配置运行设备：优先GPU，自动回退CPU
        """
        info = {
            'gpu_available': False,
            'gpu_devices': [],
            'using': 'CPU',
        }
        try:
            gpus = tf.config.list_physical_devices('GPU')
            if gpus:
                for gpu in gpus:
                    tf.config.experimental.set_memory_growth(gpu, True)
                info['gpu_available'] = True
                info['gpu_devices'] = [d.name for d in gpus]
                info['using'] = 'GPU'
            print(f"运行设备: {info['using']}")
            if info['gpu_devices']:
                print(f"检测到GPU: {info['gpu_devices']}")
        except Exception as e:
            print(f"设备初始化警告: {e}，将继续使用CPU")
        return info

    def _build_2d_model(self, input_shape, num_classes):
        model = tf.keras.Sequential([
            tf.keras.layers.Input(shape=input_shape),
            tf.keras.layers.Conv2D(32, (3, 3), padding='same', activation='relu'),
            tf.keras.layers.BatchNormalization(),
            tf.keras.layers.MaxPooling2D((2, 2)),
            tf.keras.layers.Dropout(0.25),
            tf.keras.layers.Conv2D(64, (3, 3), padding='same', activation='relu'),
            tf.keras.layers.BatchNormalization(),
            tf.keras.layers.MaxPooling2D((2, 2)),
            tf.keras.layers.Dropout(0.25),
            tf.keras.layers.Conv2D(128, (3, 3), padding='same', activation='relu'),
            tf.keras.layers.BatchNormalization(),
            tf.keras.layers.GlobalAveragePooling2D(),
            tf.keras.layers.Dense(128, activation='relu'),
            tf.keras.layers.Dropout(0.35),
            tf.keras.layers.Dense(num_classes, activation='softmax')
        ])
        return model

    def _focal_loss(self, gamma=2.0, alpha=0.25):
        def loss(y_true, y_pred):
            y_pred = tf.clip_by_value(y_pred, 1e-7, 1.0 - 1e-7)
            ce = -y_true * tf.math.log(y_pred)
            weight = alpha * tf.pow(1.0 - y_pred, gamma)
            return tf.reduce_mean(tf.reduce_sum(weight * ce, axis=-1))
        return loss

    def _mixup_data(self, X, y, alpha=0.2):
        if alpha <= 0:
            return X, y
        rng = np.random.default_rng(42)
        lam = rng.beta(alpha, alpha, size=len(X)).astype(np.float32)
        idx = rng.permutation(len(X))
        lam_x = lam.reshape((-1,) + (1,) * (X.ndim - 1))
        lam_y = lam.reshape((-1, 1))
        x_mixed = lam_x * X + (1.0 - lam_x) * X[idx]
        y_mixed = lam_y * y + (1.0 - lam_y) * y[idx]
        return x_mixed.astype(np.float32), y_mixed.astype(np.float32)
        
    def extract_features_from_audio(self, file_path, sr=22050*2, duration=2.5, offset=0.5):
        """
        从音频文件提取MFCC特征
        
        Args:
            file_path: 音频文件路径
            sr: 采样率
            duration: 时长限制
            offset: 偏移量
            
        Returns:
            mfcc特征 (1维数组)
        """
        try:
            X, sample_rate = librosa.load(
                file_path, res_type='kaiser_fast',
                duration=duration, sr=sr, offset=offset
            )
            mel = librosa.feature.melspectrogram(
                y=X, sr=sample_rate, n_mels=128, n_fft=2048, hop_length=512
            )
            logmel = librosa.power_to_db(mel, ref=np.max).astype(np.float32)
            target_frames = 216
            if logmel.shape[1] < target_frames:
                pad = target_frames - logmel.shape[1]
                logmel = np.pad(logmel, ((0, 0), (0, pad)), mode='constant')
            else:
                logmel = logmel[:, :target_frames]
            return logmel
        except Exception as e:
            print(f"错误: 无法从 {file_path} 提取特征: {e}")
            return None
    
    def infer_label_from_filename(self, filename):
        """从文件名推断情感标签"""
        base = filename.strip()
        lower = base.lower()
        
        # RAVDESS格式
        parts = Path(base).stem.split('-')
        _ravdess_map = {
            '02': 'calm',
            '03': 'happy',
            '04': 'sad',
            '05': 'angry',
            '06': 'fearful',
        }
        
        if len(parts) >= 7 and parts[2] in _ravdess_map:
            try:
                actor_id = int(parts[6])
                gender = 'female' if actor_id % 2 == 0 else 'male'
                return f"{gender}_{_ravdess_map[parts[2]]}"
            except ValueError:
                pass
        
        # 自定义标签
        if lower.startswith('euphoric') or lower.startswith('joyfully'):
            return 'happy'
        if lower.startswith('sad'):
            return 'sad'
        if lower.startswith('surprised'):
            return 'surprised'
        
        return None

    def load_metadata_labels(self, data_dir, metadata_path=None):
        """
        读取 metadata.csv 标签映射，要求至少包含 filename,label 两列
        """
        if metadata_path is None:
            metadata_path = Path(data_dir) / 'metadata.csv'
        else:
            metadata_path = Path(metadata_path)

        if not metadata_path.exists():
            return {}

        df_meta = pd.read_csv(metadata_path)
        required_cols = {'filename', 'label'}
        if not required_cols.issubset(set(df_meta.columns)):
            raise ValueError(
                f"metadata.csv 缺少必要列。需要 {required_cols}，实际为 {set(df_meta.columns)}"
            )

        label_map = {}
        for _, row in df_meta.iterrows():
            fn = str(row['filename']).strip()
            lb = str(row['label']).strip()
            if fn and lb:
                label_map[fn] = lb
                label_map[Path(fn).name] = lb
                label_map[fn.lower()] = lb
                label_map[Path(fn).name.lower()] = lb
        return label_map
    
    def load_data(self, data_dir, metadata_path=None):
        """
        加载并处理训练数据
        
        Args:
            data_dir: 训练数据目录
            
        Returns:
            pandas DataFrame 包含特征和标签
        """
        path = Path(data_dir)
        if not path.exists():
            raise FileNotFoundError(f"数据目录不存在: {data_dir}")
        
        records = []
        skipped_files = []
        fallback_labeled = 0
        metadata_labeled = 0

        print(f"正在加载数据从: {data_dir}")
        label_map = self.load_metadata_labels(data_dir, metadata_path=metadata_path)
        if label_map:
            print(f"已加载 metadata 标签映射: {len(label_map)} 条")
        else:
            print("未找到 metadata.csv，将回退到文件名规则推断标签")
        
        # 递归遍历所有子目录
        for root, dirs, files in os.walk(path):
            for file in sorted(files):
                if file.endswith(('.wav', '.mp3', '.flac', '.ogg')):
                    fpath = os.path.join(root, file)
                    
                    key_candidates = [
                        file,
                        file.lower(),
                        str(Path(fpath).relative_to(path)).replace("\\", "/"),
                        str(Path(fpath).relative_to(path)).replace("\\", "/").lower(),
                    ]
                    label = None
                    for key in key_candidates:
                        if key in label_map:
                            label = label_map[key]
                            metadata_labeled += 1
                            break

                    if label is None:
                        label = self.infer_label_from_filename(file)
                        if label is not None:
                            fallback_labeled += 1
                    if label is None:
                        skipped_files.append(file)
                        continue
                    
                    mfccs = self.extract_features_from_audio(fpath)
                    if mfccs is not None:
                        records.append({
                            'feature': mfccs,
                            'label': label,
                            'filename': file
                        })
        
        if len(records) == 0:
            raise ValueError(f"未找到有效的训练样本。检查 {data_dir} 中的文件")
        
        df = pd.DataFrame(records)
        print(f"成功加载 {len(df)} 个样本, 跳过 {len(skipped_files)} 个文件")
        print(f"标签来源: metadata={metadata_labeled}, filename_fallback={fallback_labeled}")
        if skipped_files:
            print(f"前10个被跳过文件: {skipped_files[:10]}")

        return df

    def augment_features(self, X, y_raw, augment_factor=1, noise_std=0.01, scale_std=0.05):
        """
        在特征层做增强，仅用于训练集:
        - 加性噪声
        - 幅值缩放
        - 轻微时序滚动
        """
        if augment_factor <= 0:
            return X, y_raw

        rng = np.random.default_rng(42)
        x_aug_list = [X]
        y_aug_list = [y_raw]

        for _ in range(augment_factor):
            noise = rng.normal(0.0, noise_std, size=X.shape).astype(np.float32)
            scale_shape = (X.shape[0],) + (1,) * (X.ndim - 1)
            scale = rng.normal(1.0, scale_std, size=scale_shape).astype(np.float32)
            shift = rng.integers(-2, 3, size=X.shape[0])

            x_new = (X * scale) + noise
            for i, s in enumerate(shift):
                if s != 0:
                    x_new[i] = np.roll(x_new[i], s, axis=-1)

            x_aug_list.append(x_new.astype(np.float32))
            y_aug_list.append(y_raw.copy())

        X_out = np.concatenate(x_aug_list, axis=0)
        y_out = np.concatenate(y_aug_list, axis=0)
        return X_out, y_out

    def augment_minority_classes(self, X, y_raw, target_ratio=1.0, noise_std=0.012, scale_std=0.06):
        """
        按类别不均衡做定向增强：
        将小类样本数补到 max_count * target_ratio
        """
        if target_ratio <= 0:
            return X, y_raw

        y_raw = np.asarray(y_raw).astype(str)
        unique_labels, counts = np.unique(y_raw, return_counts=True)
        class_counts = {lb: int(ct) for lb, ct in zip(unique_labels, counts)}
        max_count = max(class_counts.values()) if class_counts else 0
        target_count = int(max_count * target_ratio)
        if target_count <= 0:
            return X, y_raw

        rng = np.random.default_rng(42)
        x_aug_list = [X.astype(np.float32)]
        y_aug_list = [y_raw]
        total_added = 0

        for label, count in class_counts.items():
            need = target_count - count
            if need <= 0:
                continue
            idx = np.where(y_raw == label)[0]
            if len(idx) == 0:
                continue
            sample_idx = rng.choice(idx, size=need, replace=True)
            x_base = X[sample_idx].astype(np.float32)
            noise = rng.normal(0.0, noise_std, size=x_base.shape).astype(np.float32)
            scale_shape = (x_base.shape[0],) + (1,) * (x_base.ndim - 1)
            scale = rng.normal(1.0, scale_std, size=scale_shape).astype(np.float32)
            shift = rng.integers(-3, 4, size=x_base.shape[0])
            x_new = (x_base * scale) + noise
            for i, s in enumerate(shift):
                if s != 0:
                    x_new[i] = np.roll(x_new[i], s, axis=-1)

            y_new = np.array([label] * need, dtype=str)
            x_aug_list.append(x_new.astype(np.float32))
            y_aug_list.append(y_new)
            total_added += need

        X_out = np.concatenate(x_aug_list, axis=0)
        y_out = np.concatenate(y_aug_list, axis=0)
        print(f"定向增强完成: 原样本={len(y_raw)}, 新增={total_added}, 增强后={len(y_out)}")
        return X_out, y_out

    def _normalize_features(self, X_train, X_test):
        self.feature_mean = float(np.mean(X_train))
        self.feature_std = float(np.std(X_train) + 1e-6)
        X_train = ((X_train - self.feature_mean) / self.feature_std).astype(np.float32)
        X_test = ((X_test - self.feature_mean) / self.feature_std).astype(np.float32)
        return X_train, X_test

    def prepare_data(self, df, test_size=0.2, augment_factor=1, balanced_augment=True, target_ratio=1.0):
        """
        准备训练和测试数据
        
        Args:
            df: 包含特征和标签的DataFrame
            test_size: 测试集比例
        """
        X_all = np.stack(df['feature'].values).astype(np.float32)
        y_all_raw = np.asarray(df['label']).ravel().astype(str)
        stratify_col = y_all_raw if pd.Series(y_all_raw).value_counts().min() >= 2 else None
        X_train, X_test, y_train_raw, y_test_raw = train_test_split(
            X_all, y_all_raw, test_size=test_size, random_state=42, stratify=stratify_col
        )

        # 按类别不均衡做定向增强（仅训练集）
        if balanced_augment:
            X_train, y_train_raw = self.augment_minority_classes(
                X_train, y_train_raw, target_ratio=target_ratio
            )

        # 通用特征增强只作用于训练集
        # 2D 频谱下不使用向量级通用增强，避免破坏时频结构
        
        # 标签编码
        self.label_encoder = LabelEncoder()
        self.label_encoder.fit(np.concatenate([y_train_raw, y_test_raw]))
        
        y_train_idx = self.label_encoder.transform(y_train_raw)
        y_test_idx = self.label_encoder.transform(y_test_raw)

        y_train = to_categorical(y_train_idx,
                                num_classes=len(self.label_encoder.classes_))
        y_test = to_categorical(y_test_idx,
                               num_classes=len(self.label_encoder.classes_))
        
        X_train, X_test = self._normalize_features(X_train, X_test)
        self.x_train = np.expand_dims(X_train, axis=-1)
        self.x_test = np.expand_dims(X_test, axis=-1)
        self.y_train = y_train
        self.y_test = y_test
        self.y_train_raw = y_train_raw
        self.y_test_raw = y_test_raw
        self.y_train_idx = y_train_idx
        self.y_test_idx = y_test_idx

        print(f"训练集大小: {self.x_train.shape}")
        print(f"测试集大小: {self.x_test.shape}")
        print(f"类别数: {len(self.label_encoder.classes_)}")
        print(f"类别: {list(self.label_encoder.classes_)}")
        
        return self.x_train, self.y_train, self.x_test, self.y_test
    
    def build_model(self):
        """构建CNN模型"""
        num_classes = self.y_train.shape[1]
        self.model = self._build_2d_model(self.x_train.shape[1:], num_classes)
        
        print("模型已构建")
        self.model.summary()
        
        return self.model
    
    def train(
        self,
        epochs=140,
        batch_size=32,
        verbose=1,
        patience=20,
        lr_patience=8,
        use_focal_loss=False,
        use_cosine_decay=False,
        use_mixup=False,
        mixup_alpha=0.2
    ):
        """
        训练模型
        
        Args:
            epochs: 训练轮数
            batch_size: 批大小
            verbose: 详细程度
            
        Returns:
            训练历史
        """
        if self.model is None:
            self.build_model()
        
        batch_size = min(batch_size, len(self.x_train))
        
        class_values = np.unique(self.y_train_idx)
        class_weights_arr = compute_class_weight(
            class_weight='balanced',
            classes=class_values,
            y=self.y_train_idx
        )
        class_weight = {int(c): float(w) for c, w in zip(class_values, class_weights_arr)}
        print(f"class_weight: {class_weight}")

        # 从训练集再切分验证集，避免把测试集用于早停和调参
        x_train_fit, x_val, y_train_fit, y_val, y_train_idx_fit, _ = train_test_split(
            self.x_train,
            self.y_train,
            self.y_train_idx,
            test_size=0.15,
            random_state=42,
            stratify=self.y_train_idx if len(np.unique(self.y_train_idx)) > 1 else None
        )

        steps_per_epoch = max(1, int(np.ceil(len(x_train_fit) / batch_size)))
        if use_cosine_decay:
            lr_schedule = tf.keras.optimizers.schedules.CosineDecay(
                initial_learning_rate=3e-4,
                decay_steps=max(steps_per_epoch * epochs, 100),
                alpha=0.1
            )
            optimizer = tf.keras.optimizers.Adam(learning_rate=lr_schedule)
        else:
            optimizer = tf.keras.optimizers.Adam(learning_rate=3e-4)
        loss_fn = self._focal_loss(gamma=2.0, alpha=0.25) if use_focal_loss else 'categorical_crossentropy'
        self.model.compile(loss=loss_fn, optimizer=optimizer, metrics=['accuracy'])

        if use_mixup:
            x_mix, y_mix = self._mixup_data(x_train_fit, y_train_fit, alpha=mixup_alpha)
            x_train_fit = np.concatenate([x_train_fit, x_mix], axis=0)
            y_train_fit = np.concatenate([y_train_fit, y_mix], axis=0)

        callbacks = [
            EarlyStopping(
                monitor='val_loss',
                patience=patience,
                mode='min',
                restore_best_weights=True,
                verbose=1
            ),
        ]
        if not use_cosine_decay:
            callbacks.append(
                ReduceLROnPlateau(
                    monitor='val_loss',
                    factor=0.6,
                    patience=lr_patience,
                    min_lr=1e-6,
                    verbose=1
                )
            )

        history = self.model.fit(
            x_train_fit, y_train_fit,
            batch_size=batch_size,
            epochs=epochs,
            validation_data=(x_val, y_val),
            class_weight=class_weight,
            callbacks=callbacks,
            verbose=verbose
        )

        self.train_history = history.history
        return history

    def cross_validate_kfold(
        self,
        df,
        n_splits=5,
        epochs=80,
        batch_size=32,
        patience=10,
        lr_patience=4,
        augment_factor=1,
        balanced_augment=True,
        target_ratio=1.0,
        use_focal_loss=False,
        use_cosine_decay=False,
        use_mixup=False,
        mixup_alpha=0.2,
        fit_verbose=1,
    ):
        """
        5-fold 交叉验证，输出每折准确率和均值/标准差
        """
        # 兼容 1D 特征 (N, D) 和 2D 频谱特征 (N, H, W)
        X_all = np.stack(df['feature'].values).astype(np.float32)
        y_all_raw = np.asarray(df['label']).ravel().astype(str)

        label_encoder = LabelEncoder()
        y_all_idx = label_encoder.fit_transform(y_all_raw)
        num_classes = len(label_encoder.classes_)

        skf = StratifiedKFold(n_splits=n_splits, shuffle=True, random_state=42)
        fold_accuracies = []

        print("\n" + "=" * 60)
        print(f"开始 {n_splits}-fold 交叉验证")
        print("=" * 60)

        for fold_idx, (train_idx, val_idx) in enumerate(skf.split(X_all, y_all_idx), start=1):
            print(f"\n[Fold {fold_idx}/{n_splits}]")
            t0 = time.time()
            X_train = X_all[train_idx].copy()
            y_train_raw = y_all_raw[train_idx].copy()
            X_val = X_all[val_idx].copy()
            y_val_idx = y_all_idx[val_idx].copy()

            if balanced_augment:
                X_train, y_train_raw = self.augment_minority_classes(
                    X_train, y_train_raw, target_ratio=target_ratio
                )
            # 2D 频谱分支保持结构化输入，不做向量级通用增强

            y_train_idx = label_encoder.transform(y_train_raw)

            mean = float(np.mean(X_train))
            std = float(np.std(X_train) + 1e-6)
            X_train = ((X_train - mean) / std).astype(np.float32)
            X_val = ((X_val - mean) / std).astype(np.float32)

            x_train = np.expand_dims(X_train, axis=-1)
            x_val = np.expand_dims(X_val, axis=-1)
            y_train = to_categorical(y_train_idx, num_classes=num_classes)
            y_val = to_categorical(y_val_idx, num_classes=num_classes)

            class_values = np.unique(y_train_idx)
            class_weights_arr = compute_class_weight(
                class_weight='balanced',
                classes=class_values,
                y=y_train_idx
            )
            class_weight = {int(c): float(w) for c, w in zip(class_values, class_weights_arr)}

            model = self._build_2d_model(x_train.shape[1:], num_classes)

            steps_per_epoch = max(1, int(np.ceil(len(x_train) / max(1, min(batch_size, len(x_train))))))
            if use_cosine_decay:
                lr_schedule = tf.keras.optimizers.schedules.CosineDecay(
                    initial_learning_rate=3e-4,
                    decay_steps=max(steps_per_epoch * epochs, 100),
                    alpha=0.1
                )
                optimizer = tf.keras.optimizers.Adam(learning_rate=lr_schedule)
            else:
                optimizer = tf.keras.optimizers.Adam(learning_rate=3e-4)
            loss_fn = self._focal_loss(gamma=2.0, alpha=0.25) if use_focal_loss else 'categorical_crossentropy'
            model.compile(loss=loss_fn, optimizer=optimizer, metrics=['accuracy'])

            if use_mixup:
                x_mix, y_mix = self._mixup_data(x_train, y_train, alpha=mixup_alpha)
                x_train = np.concatenate([x_train, x_mix], axis=0)
                y_train = np.concatenate([y_train, y_mix], axis=0)
            callbacks = [
                EarlyStopping(
                    monitor='val_loss',
                    patience=patience,
                    mode='min',
                    restore_best_weights=True,
                    verbose=0
                ),
            ]
            if not use_cosine_decay:
                callbacks.append(
                    ReduceLROnPlateau(
                        monitor='val_loss',
                        factor=0.6,
                        patience=lr_patience,
                        min_lr=1e-6,
                        verbose=0
                    )
                )

            model.fit(
                x_train, y_train,
                batch_size=min(batch_size, len(x_train)),
                epochs=epochs,
                validation_data=(x_val, y_val),
                class_weight=class_weight,
                callbacks=callbacks,
                verbose=fit_verbose
            )

            val_preds = model.predict(x_val, batch_size=32, verbose=0).argmax(axis=1)
            val_acc = accuracy_score(y_val_idx, val_preds)
            fold_accuracies.append(float(val_acc))
            print(f"Fold {fold_idx} accuracy: {val_acc:.4f}, elapsed={time.time() - t0:.1f}s")

        mean_acc = float(np.mean(fold_accuracies))
        std_acc = float(np.std(fold_accuracies))
        print("\n" + "-" * 60)
        print(f"{n_splits}-fold accuracy: {fold_accuracies}")
        print(f"平均准确率: {mean_acc:.4f}")
        print(f"标准差: {std_acc:.4f}")
        print("-" * 60)

        return {
            'n_splits': int(n_splits),
            'fold_accuracies': fold_accuracies,
            'mean_accuracy': mean_acc,
            'std_accuracy': std_acc,
        }
    
    def save_model(self, save_dir='saved_models'):
        """保存模型"""
        if not os.path.exists(save_dir):
            os.makedirs(save_dir)
        
        model_path = os.path.join(save_dir, 'Emotion_Voice_Detection_Model.h5')
        self.model.save(model_path)
        print(f"模型已保存到: {model_path}")
        
        # 保存标签编码器
        encoder_path = os.path.join(save_dir, 'label_encoder.npy')
        np.save(encoder_path, self.label_encoder.classes_)
        
        return model_path
    
    def load_model(self, model_path):
        """加载预训练模型"""
        self.model = tf.keras.models.load_model(model_path, compile=False)
        opt = tf.keras.optimizers.Adam(learning_rate=3e-4)
        self.model.compile(loss='categorical_crossentropy', optimizer=opt, metrics=['accuracy'])
        print(f"模型已加载: {model_path}")
    
    def predict(self):
        """预测测试集"""
        if self.model is None:
            raise ValueError("模型未加载或未训练")
        
        preds = self.model.predict(self.x_test, batch_size=32, verbose=1)
        preds_labels = preds.argmax(axis=1)
        self.predictions = self.label_encoder.inverse_transform(preds_labels)
        
        return self.predictions
    
    def calculate_metrics(self):
        """计算性能指标"""
        if self.predictions is None:
            self.predict()

        final_lr = None
        if self.model is not None:
            try:
                lr_obj = self.model.optimizer.learning_rate
                if isinstance(lr_obj, tf.keras.optimizers.schedules.LearningRateSchedule):
                    step = int(tf.keras.backend.get_value(self.model.optimizer.iterations))
                    final_lr = float(tf.keras.backend.get_value(lr_obj(step)))
                else:
                    final_lr = float(tf.keras.backend.get_value(lr_obj))
            except Exception:
                final_lr = None
        
        y_test_labels = self.label_encoder.inverse_transform(self.y_test.argmax(axis=1))
        
        # 混淆矩阵
        cm = confusion_matrix(y_test_labels, self.predictions, 
                             labels=self.label_encoder.classes_)
        
        # 准确率
        acc = accuracy_score(y_test_labels, self.predictions)
        bal_acc = balanced_accuracy_score(y_test_labels, self.predictions)

        # 精确率、召回率、F1
        precision = precision_score(y_test_labels, self.predictions, 
                                   labels=self.label_encoder.classes_, 
                                   average='weighted', zero_division=0)
        recall = recall_score(y_test_labels, self.predictions, 
                            labels=self.label_encoder.classes_, 
                            average='weighted', zero_division=0)
        f1 = f1_score(y_test_labels, self.predictions, 
                     labels=self.label_encoder.classes_, 
                     average='weighted', zero_division=0)
        macro_precision = precision_score(
            y_test_labels, self.predictions,
            labels=self.label_encoder.classes_, average='macro', zero_division=0
        )
        macro_recall = recall_score(
            y_test_labels, self.predictions,
            labels=self.label_encoder.classes_, average='macro', zero_division=0
        )
        macro_f1 = f1_score(
            y_test_labels, self.predictions,
            labels=self.label_encoder.classes_, average='macro', zero_division=0
        )

        report_dict = classification_report(
            y_test_labels,
            self.predictions,
            labels=self.label_encoder.classes_,
            output_dict=True,
            zero_division=0
        )

        per_class_metrics = []
        for cls in self.label_encoder.classes_:
            stats = report_dict.get(cls, {})
            per_class_metrics.append({
                'label': cls,
                'support': int(stats.get('support', 0)),
                'precision': float(stats.get('precision', 0.0)),
                'recall': float(stats.get('recall', 0.0)),
                'f1_score': float(stats.get('f1-score', 0.0)),
            })

        self.metrics = {
            # 兼容旧格式
            'confusion_matrix': cm.tolist(),
            'accuracy': float(acc),
            'precision': float(precision),
            'recall': float(recall),
            'f1_score': float(f1),
            'classes': list(self.label_encoder.classes_),
            'classification_report': report_dict,
            # 新增结构化报告
            'overall': {
                'accuracy': float(acc),
                'balanced_accuracy': float(bal_acc),
                'weighted_precision': float(precision),
                'weighted_recall': float(recall),
                'weighted_f1_score': float(f1),
                'macro_precision': float(macro_precision),
                'macro_recall': float(macro_recall),
                'macro_f1_score': float(macro_f1),
            },
            'confusion_matrix_report': {
                'labels': list(self.label_encoder.classes_),
                'matrix': cm.tolist(),
            },
            'per_class_metrics': per_class_metrics,
            'dataset_summary': {
                'train_samples': int(len(self.y_train_raw)) if self.y_train_raw is not None else 0,
                'test_samples': int(len(self.y_test_raw)) if self.y_test_raw is not None else 0,
                'num_classes': int(len(self.label_encoder.classes_)),
                'train_distribution': pd.Series(self.y_train_raw).value_counts().to_dict() if self.y_train_raw is not None else {},
                'test_distribution': pd.Series(self.y_test_raw).value_counts().to_dict() if self.y_test_raw is not None else {},
            },
            'training_summary': {
                'epochs_trained': int(len(self.train_history.get('loss', []))) if self.train_history else None,
                'best_val_loss': float(np.min(self.train_history['val_loss'])) if self.train_history and self.train_history.get('val_loss') else None,
                'best_val_accuracy': float(np.max(self.train_history['val_accuracy'])) if self.train_history and self.train_history.get('val_accuracy') else None,
                'final_learning_rate': final_lr,
            }
        }
        
        print("\n" + "="*50)
        print("性能指标")
        print("="*50)
        print(f"准确率 (Accuracy): {acc:.4f}")
        print(f"平衡准确率 (Balanced Accuracy): {bal_acc:.4f}")
        print(f"精确率 (Precision): {precision:.4f}")
        print(f"召回率 (Recall): {recall:.4f}")
        print(f"F1值: {f1:.4f}")
        print("\n混淆矩阵:")
        print(cm)
        print("\n详细分类报告:")
        print(classification_report(
            y_test_labels, self.predictions,
            labels=self.label_encoder.classes_, zero_division=0
        ))
        
        return self.metrics
    
    def save_metrics(self, output_path='metrics.json'):
        """保存指标到JSON文件"""
        with open(output_path, 'w', encoding='utf-8') as f:
            json.dump(self.metrics, f, indent=2, ensure_ascii=False)
        print(f"指标已保存到: {output_path}")
    
    def print_summary(self):
        """打印摘要"""
        if not self.metrics:
            return
        
        print("\n" + "="*60)
        print("情感识别模型性能摘要")
        print("="*60)
        print(f"准确率:  {self.metrics['accuracy']:.4f}")
        print(f"精确率:  {self.metrics['precision']:.4f}")
        print(f"召回率:  {self.metrics['recall']:.4f}")
        print(f"F1 值:   {self.metrics['f1_score']:.4f}")
        print(f"类别数:  {len(self.metrics['classes'])}")
        print(f"类别:    {self.metrics['classes']}")
        print("="*60)


def main():
    """主函数 - 完整的训练和评估流程"""
    
    # 配置路径
    current_dir = Path(__file__).parent.parent.parent.parent.parent
    data_dir = current_dir / 'traindata'
    model_save_dir = current_dir / 'backend' / 'voice-interaction' / 'src' / 'main' / 'resources' / 'saved_models'
    
    print(f"当前目录: {current_dir}")
    print(f"数据目录: {data_dir}")
    print(f"模型保存目录: {model_save_dir}")
    
    # 创建模型实例
    model = EmotionRecognitionModel()
    
    try:
        # 1. 加载数据
        print("\n步骤 1: 加载数据...")
        df = model.load_data(str(data_dir))
        
        # 2. 准备数据
        print("\n步骤 2: 准备数据...")
        model.prepare_data(df)
        
        # 3. 构建模型
        print("\n步骤 3: 构建模型...")
        model.build_model()
        
        # 4. 训练模型
        print("\n步骤 4: 训练模型...")
        model.train(epochs=100, batch_size=16)
        
        # 5. 保存模型
        print("\n步骤 5: 保存模型...")
        model.save_model(str(model_save_dir))
        
        # 6. 计算指标
        print("\n步骤 6: 计算性能指标...")
        model.calculate_metrics()
        
        # 7. 保存指标
        print("\n步骤 7: 保存指标...")
        metrics_path = model_save_dir / 'metrics.json'
        model.save_metrics(str(metrics_path))
        
        # 8. 打印摘要
        model.print_summary()
        
    except Exception as e:
        print(f"发生错误: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)


if __name__ == '__main__':
    main()

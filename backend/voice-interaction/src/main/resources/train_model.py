#!/usr/bin/env python3
"""
情感识别模型 - 快速启动脚本
直接运行此脚本来训练模型并计算性能指标
"""

import sys
import os
from pathlib import Path
import re
import csv
import shutil

# 添加项目路径到Python路径
project_root = Path(__file__).parent.parent.parent
sys.path.insert(0, str(project_root))

# 导入模型模块
try:
    from backend.voice_interaction.src.main.resources.emotion_model import EmotionRecognitionModel
except ImportError:
    # 备选导入路径
    sys.path.insert(0, str(Path(__file__).parent))
    from emotion_model import EmotionRecognitionModel


def _safe_name(text):
    text = str(text).strip().lower()
    text = re.sub(r"\s+", "_", text)
    text = re.sub(r"[^a-z0-9_\-]", "", text)
    return text or "unknown"


def _find_audio_and_label_columns(ds):
    features = getattr(ds, "features", {})
    cols = list(getattr(ds, "column_names", []))

    audio_col = None
    for c in cols:
        f = features.get(c)
        if f is not None and f.__class__.__name__.lower() == "audio":
            audio_col = c
            break
    if audio_col is None:
        for c in ["audio", "speech", "wav", "waveform"]:
            if c in cols:
                audio_col = c
                break

    label_col = None
    for c in ["emotion", "label", "category", "class", "style"]:
        if c in cols:
            label_col = c
            break

    if audio_col is None or label_col is None:
        raise ValueError(f"无法识别音频列/标签列。columns={cols}")
    return audio_col, label_col


def _has_cached_jvnv_dataset(data_dir):
    target_dir = Path(data_dir) / "hf_jvnv"
    metadata_path = Path(data_dir) / "metadata.csv"
    if not target_dir.exists() or not metadata_path.exists():
        return False
    has_audio = any(target_dir.glob("*.wav"))
    if not has_audio:
        return False
    try:
        with open(metadata_path, "r", encoding="utf-8") as f:
            # 至少包含表头 + 一条数据
            return sum(1 for _ in f) >= 2
    except OSError:
        return False


def download_jvnv_to_traindata(data_dir, max_samples=1200):
    """
    从 Hugging Face 拉取 asahi417/jvnv-emotional-speech-corpus，
    写入 traindata/hf_jvnv/*.wav 并生成 metadata.csv
    """
    try:
        from datasets import load_dataset, concatenate_datasets, Audio
        import soundfile as sf
    except ModuleNotFoundError as e:
        pkg = getattr(e, "name", "unknown")
        raise ModuleNotFoundError(
            f"缺少Python依赖: '{pkg}'。\n"
            f"请先安装依赖后再运行训练脚本：\n"
            f"  {sys.executable} -m pip install -r requirements.txt\n"
            f"当前工作目录建议为: {Path(__file__).parent}"
        ) from e

    print("\n" + "=" * 60)
    print("准备 Hugging Face 数据集: asahi417/jvnv-emotional-speech-corpus")
    print("=" * 60)

    if _has_cached_jvnv_dataset(data_dir):
        print(f"[SKIP] 检测到本地缓存，直接复用: {Path(data_dir) / 'hf_jvnv'}")
        print(f"[SKIP] 检测到本地标签文件: {Path(data_dir) / 'metadata.csv'}")
        return None

    ds_obj = load_dataset("asahi417/jvnv-emotional-speech-corpus")
    if hasattr(ds_obj, "keys"):
        parts = [ds_obj[k] for k in ds_obj.keys()]
        ds = concatenate_datasets(parts) if len(parts) > 1 else parts[0]
    else:
        ds = ds_obj

    audio_col, label_col = _find_audio_and_label_columns(ds)
    # 避免 datasets 在迭代时自动解码音频（会依赖 torchcodec）
    ds = ds.cast_column(audio_col, Audio(decode=False))
    print(f"检测到列: audio='{audio_col}', label='{label_col}', total={len(ds)}")

    target_dir = Path(data_dir) / "hf_jvnv"
    tmp_dir = Path(data_dir) / "jvnv_tmp"
    if tmp_dir.exists():
        shutil.rmtree(tmp_dir, ignore_errors=True)
    tmp_dir.mkdir(parents=True, exist_ok=True)
    target_dir.mkdir(parents=True, exist_ok=True)
    metadata_path = Path(data_dir) / "metadata.csv"

    rows = []
    written = 0
    skipped = 0

    for i, sample in enumerate(ds):
        if written >= max_samples:
            break
        try:
            raw_label = sample[label_col]
            label = _safe_name(raw_label)
            audio = sample[audio_col]
            if not isinstance(audio, dict):
                skipped += 1
                continue

            rel_name = f"hf_jvnv/{label}_{i:06d}.wav"
            wav_path = tmp_dir / Path(rel_name).name

            # decode=False 下常见格式: {"path": ...} 或 {"bytes": ...}
            # 某些数据集会提供无法直接访问的相对 path，因此优先使用 bytes。
            if audio.get("bytes"):
                raw = audio["bytes"]
                if raw is None or len(raw) == 0:
                    skipped += 1
                    continue
                with open(wav_path, "wb") as f:
                    f.write(raw)
            elif audio.get("path"):
                src = Path(audio["path"])
                if not src.exists():
                    skipped += 1
                    continue
                shutil.copyfile(str(src), str(wav_path))
            elif "array" in audio and "sampling_rate" in audio:
                arr = audio["array"]
                sr = int(audio["sampling_rate"])
                if arr is None or len(arr) == 0:
                    skipped += 1
                    continue
                sf.write(str(wav_path), arr, sr)
            else:
                skipped += 1
                continue

            rows.append((rel_name, label))
            written += 1
        except Exception:
            skipped += 1

    if written == 0:
        shutil.rmtree(tmp_dir, ignore_errors=True)
        raise ValueError("数据集下载成功，但未写入有效样本。")

    # 原子替换目录，避免中断时脏数据
    if target_dir.exists():
        shutil.rmtree(target_dir, ignore_errors=True)
    target_dir.mkdir(parents=True, exist_ok=True)
    for file in tmp_dir.iterdir():
        shutil.move(str(file), str(target_dir / file.name))
    shutil.rmtree(tmp_dir, ignore_errors=True)

    # 生成 metadata.csv
    with open(metadata_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["filename", "label"])
        for rel_name, label in rows:
            writer.writerow([rel_name, label])

    print(f"[OK] 数据准备完成: written={written}, skipped={skipped}")
    print(f"[OK] 音频目录: {target_dir}")
    print(f"[OK] 标签文件: {metadata_path}")
    return written


def main():
    """主程序入口"""
    
    print("="*60)
    print("语音情感识别模型 - 训练与评估")
    print("="*60)
    
    # 配置路径
    root_dir = Path(__file__).parent.parent.parent.parent
    data_dir = root_dir / 'traindata'
    model_save_dir = Path(__file__).parent / 'saved_models'
    
    print(f"\n项目根目录: {root_dir}")
    print(f"数据目录: {data_dir}")
    print(f"模型保存目录: {model_save_dir}")
    
    # 确保数据目录存在
    data_dir.mkdir(parents=True, exist_ok=True)
    
    # 创建模型目录
    model_save_dir.mkdir(parents=True, exist_ok=True)

    # 固定为高精度方案，移除旧低精度分支开关
    feature_mode = "logmel_2d"
    model_variant = "cnn2d"
    use_focal_loss = True
    use_cosine_decay = True
    use_mixup = True
    cv_splits = 3
    cv_epochs = 40
    cv_patience = 6
    train_epochs = 260
    train_batch_size = 24
    train_patience = 35
    train_lr_patience = 12
    train_augment_factor = 2

    print("\n训练方案(固定高精度):")
    print(f"- feature_mode={feature_mode}, model_variant={model_variant}")
    print(f"- focal={int(use_focal_loss)}, cosine={int(use_cosine_decay)}, mixup={int(use_mixup)}")
    print(f"- cv_splits={cv_splits}, cv_epochs={cv_epochs}, cv_patience={cv_patience}")
    print(
        f"- train_epochs={train_epochs}, train_batch={train_batch_size}, "
        f"train_patience={train_patience}, train_lr_patience={train_lr_patience}, "
        f"train_augment_factor={train_augment_factor}"
    )
    
    try:
        print("\n" + "="*60)
        print("步骤 1/8: 初始化模型...")
        print("="*60)
        model = EmotionRecognitionModel(feature_mode=feature_mode, model_variant=model_variant)
        print("[OK] 模型初始化成功")
        print(
            f"[OK] 设备状态: using={model.device_info.get('using')}, "
            f"gpu_available={model.device_info.get('gpu_available')}"
        )
        
        print("\n" + "="*60)
        print("步骤 2/9: 下载并准备Jvnv数据集...")
        print("="*60)
        max_samples = int(os.getenv("HF_MAX_SAMPLES", "1200"))
        download_jvnv_to_traindata(data_dir, max_samples=max_samples)
        print("[OK] 数据集准备完成")

        print("\n" + "="*60)
        print("步骤 3/10: 加载训练数据...")
        print("="*60)
        df = model.load_data(str(data_dir))
        print(f"[OK] 成功加载 {len(df)} 个音频样本")

        print("\n" + "="*60)
        print("步骤 4/10: 进行5-fold交叉验证...")
        print("="*60)
        cv_result = model.cross_validate_kfold(
            df,
            n_splits=cv_splits,
            epochs=cv_epochs,
            batch_size=32,
            patience=cv_patience,
            lr_patience=4,
            augment_factor=1,
            balanced_augment=True,
            target_ratio=1.0,
            use_focal_loss=use_focal_loss,
            use_cosine_decay=use_cosine_decay,
            use_mixup=use_mixup,
            mixup_alpha=0.2,
            fit_verbose=1,
        )
        print(
            f"[OK] 5-fold结果: mean={cv_result['mean_accuracy']:.4f}, "
            f"std={cv_result['std_accuracy']:.4f}"
        )

        print("\n" + "="*60)
        print("步骤 5/10: 准备数据集...")
        print("="*60)
        model.prepare_data(
            df,
            test_size=0.2,
            augment_factor=train_augment_factor,
            balanced_augment=True,
            target_ratio=1.0
        )
        print("[OK] 数据集准备完成")
        
        print("\n" + "="*60)
        print("步骤 6/10: 构建模型架构...")
        print("="*60)
        model.build_model()
        print("[OK] 模型架构构建完成")
        
        print("\n" + "="*60)
        print("步骤 7/10: 训练模型...")
        print("="*60)
        print("(这可能需要数分钟...)")
        model.train(
            epochs=train_epochs,
            batch_size=train_batch_size,
            verbose=1,
            patience=train_patience,
            lr_patience=train_lr_patience,
            use_focal_loss=use_focal_loss,
            use_cosine_decay=use_cosine_decay,
            use_mixup=use_mixup,
            mixup_alpha=0.2
        )
        print("[OK] 模型训练完成")
        
        print("\n" + "="*60)
        print("步骤 8/10: 保存模型...")
        print("="*60)
        model.save_model(str(model_save_dir))
        print(f"[OK] 模型已保存到 {model_save_dir}")
        
        print("\n" + "="*60)
        print("步骤 9/10: 计算性能指标...")
        print("="*60)
        metrics = model.calculate_metrics()
        print("[OK] 性能指标计算完成")
        
        print("\n" + "="*60)
        print("步骤 10/10: 保存指标...")
        print("="*60)
        metrics_file = model_save_dir / 'metrics.json'
        model.save_metrics(str(metrics_file))
        print(f"[OK] 指标已保存到 {metrics_file}")
        
        print("\n" + "="*60)
        print("Training finished!")
        print("="*60)
        model.print_summary()
        
        return 0
        
    except Exception as e:
        print(f"\nERROR: {e}")
        import traceback
        traceback.print_exc()
        return 1


if __name__ == '__main__':
    sys.exit(main())

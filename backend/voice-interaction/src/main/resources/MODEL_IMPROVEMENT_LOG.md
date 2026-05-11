# 语音情感识别模型改进记录

## 1. 目标
- 将模型从约 `50%~60%` 的准确率提升到更高水平。
- 在提升准确率的同时，降低过拟合风险。
- 建立一套可复现、可维护的训练方案。

## 2. 核心问题回顾
- 早期方案（MFCC 统计特征 + 1D CNN）表达能力不足。
- Windows 原生 TensorFlow 2.11+ 默认无法使用 CUDA GPU。
- 训练与评估过程中出现多次兼容性问题：
  - 2D 特征在 `DataFrame` 中被当成 2D 输入导致报错。
  - 2D 增强广播维度不匹配。
  - `CosineDecay` 与 `ReduceLROnPlateau` 冲突。
  - `CosineDecay` 学习率对象在保存 metrics 时不能直接转 float。
  - 新环境缺少 `resampy` 导致 `librosa.load` 失败。

## 3. 最终采用的高精度方案

### 3.1 特征与模型结构
- 特征固定为：`log-mel spectrogram`（`128 x 216`）。
- 模型固定为：`2D CNN`（Conv2D + BatchNorm + Dropout + GlobalAveragePooling2D）。
- 删除低精度分支：
  - 移除 `mfcc_stats + cnn1d` 的训练路径。
  - 统一收敛到 `logmel_2d + cnn2d`。

### 3.2 训练策略
- 启用 `Focal Loss`：增强难样本学习能力。
- 启用 `CosineDecay`：更平滑的学习率衰减。
- 启用 `MixUp`：提升泛化能力，缓解过拟合。
- 类别不均衡处理：定向增强少数类（补齐至目标比例）。
- 保留 `EarlyStopping`，并提高耐心值。

### 3.3 验证与评估
- 交叉验证：`3-fold`（快速看趋势）。
- 训练时验证集从训练集切分，避免测试集信息泄露。
- 训练后单独计算并保存 `metrics.json`。

## 4. 当前固定训练配置（高精度）
- `feature_mode = logmel_2d`
- `model_variant = cnn2d`
- `focal = on`
- `cosine = on`
- `mixup = on`
- `cv_splits = 3`
- `cv_epochs = 40`
- `cv_patience = 6`
- `train_epochs = 260`
- `train_batch_size = 24`
- `train_patience = 35`
- `train_lr_patience = 12`
- `train_augment_factor = 2`

> 说明：上述参数已在 `train_model.py` 中作为固定高精度方案写入。

## 5. GPU 运行方案（Windows 非 WSL）
- 采用 `tensorflow-directml-plugin` 方案。
- 独立环境：`ser-gpu-py310`（Python 3.10）。
- 验证 GPU 可见：
  - `tf.config.list_physical_devices('GPU')` 返回非空。
  - 日志出现 `DirectML device enumeration`。

## 6. 关键修复点（稳定性）
- `cross_validate_kfold` 中改用 `np.stack` 支持 3D 特征。
- 2D 增强中 `scale` 改为按维度自动广播。
- `np.roll` 显式按 `axis=-1`（时间轴）滚动。
- `CosineDecay` 开启时禁用 `ReduceLROnPlateau`。
- 计算最终学习率时兼容 `LearningRateSchedule`。
- 补齐依赖 `resampy`，保证 `librosa` 正常工作。

## 7. 运行方式

### 7.1 训练（推荐）
```cmd
conda run -n ser-gpu-py310 python "e:\乱七八糟\大四\杨潇林三大件\毕设\backend\voice-interaction\src\main\resources\train_model.py"
```

### 7.2 仅评估（不重训）
```cmd
conda run -n ser-gpu-py310 python "e:\乱七八糟\大四\杨潇林三大件\毕设\backend\voice-interaction\src\main\resources\evaluate_model.py"
```

## 8. 后续可继续优化方向
- 引入说话人独立划分（speaker-independent split）。
- 引入 TTA（test-time augmentation）。
- 引入更强 backbone（如轻量化 CRNN）。
- 针对混淆类别进行定向数据清洗与重标注。

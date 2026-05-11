# 语音情感识别模型集成文档

## 项目结构

```
backend/voice-interaction/
├── src/main/
│   ├── java/com/childcare/voice/
│   │   ├── controller/
│   │   │   └── EmotionRecognitionController.java    # REST API控制器
│   │   └── service/
│   │       └── EmotionRecognitionService.java       # 业务服务层
│   └── resources/
│       ├── emotion_model.py                         # Python模型训练脚本
│       ├── train_model.py                           # 训练入口脚本
│       └── saved_models/                            # 模型保存目录
│           ├── Emotion_Voice_Detection_Model.h5     # 训练好的模型
│           ├── label_encoder.npy                    # 标签编码器
│           └── metrics.json                         # 性能指标
```

## 环境依赖

### Python依赖
```bash
pip install tensorflow librosa scikit-learn pandas numpy soundfile
```

### Java依赖
已在 `pom.xml` 中配置：
- Spring Boot 3.1.5
- org.json (JSON处理)

## 使用方法

### 1. 直接运行Python脚本训练模型

```bash
cd backend/voice-interaction/src/main/resources/
python emotion_model.py
# 或
python train_model.py
```

训练流程将自动执行：
1. 读取 `traindata` 目录音频
2. 优先读取 `metadata.csv` 标签映射
3. 提取 MFCC 特征
4. 划分训练/测试集
5. 对训练集做特征增强
6. 使用 `class_weight` + 早停 + 学习率调度训练模型
7. 输出并保存 `metrics.json`

### 2. 通过Java REST API调用

启动后端应用后可调用：

#### 训练模型
```bash
POST /api/emotion/train
curl -X POST http://localhost:8080/api/emotion/train
```

#### 获取性能指标
```bash
GET /api/emotion/metrics
curl http://localhost:8080/api/emotion/metrics
```

#### 获取摘要
```bash
GET /api/emotion/summary
curl http://localhost:8080/api/emotion/summary
```

#### 获取模型目录
```bash
GET /api/emotion/model-dir
curl http://localhost:8080/api/emotion/model-dir
```

## 训练数据与标签格式

支持音频格式：`.wav` `.mp3` `.flac` `.ogg`

### 推荐目录结构

```
traindata/
├── metadata.csv
├── studentA/
│   ├── A001.wav
│   ├── A002.wav
│   └── A003.wav
└── studentB/
    ├── B001.mp3
    └── B002.mp3
```

### metadata.csv（推荐，优先级最高）

文件路径：`traindata/metadata.csv`

必须包含两列：
- `filename`
- `label`

示例：

```csv
filename,label
studentA/A001.wav,happy
studentA/A002.wav,sad
studentA/A003.wav,surprised
studentB/B001.mp3,happy
studentB/B002.mp3,sad
```

说明：
- `filename` 支持相对路径（相对 `traindata`）或仅文件名。
- 若 `metadata.csv` 存在，系统优先使用它。
- 若某文件在 metadata 中不存在，才回退到文件名规则推断标签。

### 文件名回退规则（仅兜底）

- `euphoric*` -> `happy`
- `joyfully*` -> `happy`
- `sad*` -> `sad`
- `surprised*` -> `surprised`

## 训练策略（新版）

当前 `emotion_model.py` 已启用：
- `class_weight`：按训练集分布自动计算，缓解类别不均衡
- 特征增强：训练集上执行噪声、缩放、轻微滚动增强
- `EarlyStopping`：监控 `val_loss`，自动恢复最佳权重
- `ReduceLROnPlateau`：验证集停滞时自动降低学习率

## 模型架构

```
Input: (batch, 13, 1) [MFCC特征]
  -> Conv1D(64, 3) + ReLU + MaxPool(2)
  -> Conv1D(32, 3) + ReLU + MaxPool(2)
  -> Flatten
  -> Dense(128) + ReLU + Dropout(0.5)
  -> Dense(num_classes) + Softmax
```

## metrics.json（新版字段说明）

为兼容历史接口，旧字段仍保留：
- `accuracy`
- `precision`
- `recall`
- `f1_score`
- `classes`
- `confusion_matrix`
- `classification_report`

新增结构化字段：
- `overall`：总体指标（含 `balanced_accuracy`、macro/weighted）
- `confusion_matrix_report`：`labels + matrix`
- `per_class_metrics`：每类指标列表
- `dataset_summary`：训练/测试样本数与类别分布
- `training_summary`：训练轮次、最佳验证指标、最终学习率

### metrics.json 示例

```json
{
  "accuracy": 0.50,
  "precision": 0.50,
  "recall": 0.50,
  "f1_score": 0.4182,
  "classes": ["happy", "sad", "surprised"],
  "confusion_matrix": [[7,1,0],[4,0,0],[3,0,1]],
  "classification_report": {
    "happy": {"precision": 0.5, "recall": 0.875, "f1-score": 0.636, "support": 8},
    "sad": {"precision": 0.0, "recall": 0.0, "f1-score": 0.0, "support": 4},
    "surprised": {"precision": 1.0, "recall": 0.25, "f1-score": 0.4, "support": 4}
  },
  "overall": {
    "accuracy": 0.50,
    "balanced_accuracy": 0.375,
    "weighted_precision": 0.50,
    "weighted_recall": 0.50,
    "weighted_f1_score": 0.4182,
    "macro_precision": 0.50,
    "macro_recall": 0.375,
    "macro_f1_score": 0.3455
  },
  "confusion_matrix_report": {
    "labels": ["happy", "sad", "surprised"],
    "matrix": [[7,1,0],[4,0,0],[3,0,1]]
  },
  "per_class_metrics": [
    {"label": "happy", "support": 8, "precision": 0.5, "recall": 0.875, "f1_score": 0.6364},
    {"label": "sad", "support": 4, "precision": 0.0, "recall": 0.0, "f1_score": 0.0},
    {"label": "surprised", "support": 4, "precision": 1.0, "recall": 0.25, "f1_score": 0.4}
  ],
  "dataset_summary": {
    "train_samples": 64,
    "test_samples": 16,
    "num_classes": 3,
    "train_distribution": {"happy": 30, "sad": 18, "surprised": 16},
    "test_distribution": {"happy": 8, "sad": 4, "surprised": 4}
  },
  "training_summary": {
    "epochs_trained": 37,
    "best_val_loss": 0.9412,
    "best_val_accuracy": 0.5,
    "final_learning_rate": 0.0000025
  }
}
```

## 常见问题

### 1) 为什么准确率不高？
- 检查 `metadata.csv` 是否覆盖全部音频。
- 优先看 `overall.macro_f1_score` 和 `per_class_metrics`，不要只看 accuracy。
- 关注 `dataset_summary` 是否类别严重不均衡。

### 2) 训练很慢怎么办？
- 减少 `epochs`
- 增大 `batch_size`
- 使用 GPU 版 TensorFlow

### 3) 如何提升效果？
- 增加每类样本，特别是召回率低的类别
- 清理错误标签
- 在保证泛化的前提下增加 `augment_factor`

## 输出文件说明

| 文件 | 说明 |
|------|------|
| `Emotion_Voice_Detection_Model.h5` | 训练好的Keras模型 |
| `label_encoder.npy` | 标签编码器 |
| `metrics.json` | 新旧兼容的完整评估报告 |

## 许可证

MIT License

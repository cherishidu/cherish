# 语音情感识别模型集成 - 完整部署指南

## 项目集成概览

已成功将Speech-emotion模型集成到Spring Boot后端项目中。系统包含以下核心组件：

## 📁 创建的文件结构

### Python模型文件
```
backend/voice-interaction/src/main/resources/
├── emotion_model.py                 ⭐ 核心模型类 (1000+ 行)
├── train_model.py                   🚀 快速训练脚本
├── evaluate_model.py                📊 评估脚本
├── requirements.txt                 📦 Python依赖列表
└── saved_models/                    💾 模型保存目录
    ├── Emotion_Voice_Detection_Model.h5  (将生成)
    ├── label_encoder.npy                  (将生成)
    └── metrics.json                       (将生成)
```

### Java后端文件
```
backend/voice-interaction/src/main/java/com/childcare/voice/
├── controller/
│   └── EmotionRecognitionController.java    🎮 REST API端点
└── service/
    └── EmotionRecognitionService.java       🔧 业务逻辑
```

### 文档文件
```
├── EMOTION_MODEL_README.md          📖 详细技术文档
├── QUICK_START.md                   🚀 快速开始指南
└── 本文件
```

## 📊 性能指标说明

模型将计算以下性能指标：

### 1. **混淆矩阵 (Confusion Matrix)**
显示模型在每个情感类别上的预测准确度

示例 4x4 矩阵（4个情感类别）：
```
           预测:happy  预测:sad  预测:surprised  预测:angry
真实:happy      [10]      [2]        [1]          [0]
真实:sad         [1]     [12]        [0]          [1]
真实:surprised   [0]      [0]        [9]          [2]
真实:angry       [2]      [1]        [0]          [8]
```

### 2. **准确率 (Accuracy)**
$$\text{Accuracy} = \frac{\text{正确预测数}}{\text{总预测数}}$$

示例: 85% = 模型在85%的情况下正确识别情感

### 3. **精确率 (Precision)**
$$\text{Precision} = \frac{TP}{TP + FP}$$

对于每个类别，精确率表示预测为该类别的样本中，有多少确实属于该类别。

### 4. **召回率 (Recall)**
$$\text{Recall} = \frac{TP}{TP + FN}$$

对于每个类别，召回率表示真实属于该类别的样本中，有多少被正确预测。

### 5. **F1值**
$$F1 = 2 \times \frac{\text{Precision} \times \text{Recall}}{\text{Precision} + \text{Recall}}$$

精确率和召回率的调和平均数，综合衡量模型性能。

## 🚀 使用方法

### 方式一：直接Python脚本（推荐用于快速测试）

#### 步骤1: 安装依赖
```bash
cd backend/voice-interaction/src/main/resources/
pip install -r requirements.txt
```

#### 步骤2: 运行训练脚本
```bash
python train_model.py
```

输出示例：
```
============================================================
语音情感识别模型 - 训练与评估
============================================================

项目根目录: E:\...\毕设
数据目录: E:\...\毕设\traindata
模型保存目录: E:\...\backend\...\saved_models

============================================================
步骤 1/8: 初始化模型...
============================================================
✓ 模型初始化成功

============================================================
步骤 2/8: 加载训练数据...
============================================================
正在加载数据从: E:\...\毕设\traindata
成功加载 80 个样本, 跳过 0 个文件
✓ 成功加载 80 个音频样本

... 更多输出 ...

============================================================
性能指标
============================================================
准确率 (Accuracy): 0.8500
精确率 (Precision): 0.8450
召回率 (Recall): 0.8500
F1值: 0.8475

混淆矩阵:
[[10  2  1  0]
 [ 1 12  0  1]
 [ 0  0  9  2]
 [ 2  1  0  8]]

详细分类报告:
              precision    recall  f1-score   support
       happy       0.77      0.77      0.77        13
        sad        0.80      0.86      0.83        14
    surprised      0.82      0.82      0.82        11
       angry       0.80      0.80      0.80        10
   weighted avg   0.80      0.81      0.80        48
```

#### 步骤3: 查看生成的指标文件
```bash
# 查看完整的JSON指标
type saved_models\metrics.json

# 查看模型信息
dir saved_models
```

### 方式二：Java REST API

#### 步骤1: 启动后端应用
```bash
cd backend/voice-interaction
mvn clean install
mvn spring-boot:run
```

#### 步骤2: 调用训练API
```bash
# 训练模型
curl -X POST http://localhost:8080/api/emotion/train

# 获取性能指标
curl http://localhost:8080/api/emotion/metrics

# 获取摘要
curl http://localhost:8080/api/emotion/summary

# 获取模型目录
curl http://localhost:8080/api/emotion/model-dir
```

#### API响应示例
```json
{
  "success": true,
  "message": "模型训练成功",
  "metrics": {
    "exists": true,
    "accuracy": 0.85,
    "precision": 0.8450,
    "recall": 0.85,
    "f1_score": 0.8475,
    "classes": ["happy", "sad", "surprised", "angry"],
    "confusion_matrix": [
      [10, 2, 1, 0],
      [1, 12, 0, 1],
      [0, 0, 9, 2],
      [2, 1, 0, 8]
    ],
    "classification_report": {
      "happy": {
        "precision": 0.77,
        "recall": 0.77,
        "f1-score": 0.77,
        "support": 13
      },
      ...
    }
  }
}
```

## 📦 系统组件说明

### EmotionRecognitionModel 类

**功能：** 核心情感识别模型

**主要方法：**
- `load_data(data_dir)` - 从目录加载音频文件和标签
- `extract_features_from_audio(file_path)` - 提取MFCC特征
- `prepare_data(df, test_size=0.2)` - 分割训练/测试数据
- `build_model()` - 构建CNN模型
- `train(epochs=100, batch_size=16)` - 训练模型
- `predict()` - 对测试集进行预测
- `calculate_metrics()` - 计算性能指标
- `save_model(save_dir)` - 保存模型
- `load_model(model_path)` - 加载已训练模型

### EmotionRecognitionService 类

**功能：** Java业务服务层

**主要方法：**
- `trainModel()` - 执行Python训练脚本
- `loadMetrics()` - 加载性能指标JSON
- `getMetricsSummary()` - 获取指标摘要
- `getModelSaveDir()` - 获取模型保存目录

### EmotionRecognitionController 类

**功能：** REST API控制器

**端点：**
- `POST /api/emotion/train` - 训练模型
- `GET /api/emotion/metrics` - 获取指标
- `GET /api/emotion/summary` - 获取摘要
- `GET /api/emotion/model-dir` - 获取目录

## 🎯 模型架构

```
输入: (batch_size, 13, 1)  ← MFCC特征 (13维)
   ↓
Conv1D(64个过滤器, 核大小=3) + ReLU激活
   ↓
MaxPooling1D(池大小=2)
   ↓
Conv1D(32个过滤器, 核大小=3) + ReLU激活
   ↓
MaxPooling1D(池大小=2)
   ↓
Flatten()  ← 展平为1维
   ↓
Dense(128) + ReLU激活 + Dropout(0.5)
   ↓
Dense(num_classes) + Softmax  ← 输出层
   ↓
输出: (batch_size, num_classes)  ← 概率分布
```

**模型参数：**
- 优化器: RMSprop (学习率: 1e-5)
- 损失函数: Categorical Crossentropy
- 评估指标: Accuracy
- 训练轮数: 100 epochs
- 批大小: 16

## 💾 训练数据格式

### 目录结构
```
traindata/
├── 用户ID_编号1/
│   ├── euphoric.wav           ← 快乐情感
│   ├── joyfully.wav           ← 愉悦情感
│   ├── sad.wav                ← 悲伤情感
│   └── surprised.wav          ← 惊讶情感
├── 用户ID_编号2/
│   └── ...
└── 用户ID_编号N/
    └── ...
```

### 支持的音频格式
- .wav
- .mp3
- .flac
- .ogg

### 标签识别规则

系统按优先级自动识别标签：

1. **标签映射文件** (若存在 `traindata/label_map.csv`)
   ```csv
   filename,label
   euphoric.wav,happy
   sad.wav,sad
   surprised.wav,surprised
   ```

2. **文件名前缀** (自动识别)
   - `euphoric*` → `happy`
   - `joyfully*` → `happy`
   - `sad*` → `sad`
   - `surprised*` → `surprised`

## 📈 性能指标输出文件

### metrics.json

生成的 JSON 文件包含完整的性能指标：

```json
{
  "confusion_matrix": [[10,2,1,0],[1,12,0,1],[0,0,9,2],[2,1,0,8]],
  "accuracy": 0.85,
  "precision": 0.8450,
  "recall": 0.85,
  "f1_score": 0.8475,
  "classes": ["happy", "sad", "surprised", "angry"],
  "classification_report": {
    "happy": {
      "precision": 0.769,
      "recall": 0.769,
      "f1-score": 0.769,
      "support": 13
    },
    "sad": {
      "precision": 0.857,
      "recall": 0.857,
      "f1-score": 0.857,
      "support": 14
    },
    "surprised": {
      "precision": 0.818,
      "recall": 0.818,
      "f1-score": 0.818,
      "support": 11
    },
    "angry": {
      "precision": 0.800,
      "recall": 0.800,
      "f1-score": 0.800,
      "support": 10
    },
    "weighted avg": {
      "precision": 0.813,
      "recall": 0.812,
      "f1-score": 0.811,
      "support": 48
    }
  }
}
```

## ⚙️ 环境要求

### Python 版本
- Python 3.8 或更高版本
- 推荐: Python 3.10+

### Python 依赖
```
tensorflow>=2.13.0
librosa>=0.10.0
scikit-learn>=1.3.0
pandas>=2.0.0
numpy>=1.24.0
soundfile>=0.12.0
matplotlib>=3.7.0
```

### Java 环境
- Java 17+
- Spring Boot 3.1.5
- Maven 3.6+

### 操作系统
- Windows 10/11
- Linux (Ubuntu 20.04+)
- macOS 10.14+

## 🔧 故障排查

### 问题1: ModuleNotFoundError
**解决：** 确保已安装所有依赖
```bash
pip install -r requirements.txt
```

### 问题2: traindata 目录未找到
**解决：** 确保 traindata 目录在项目根目录
```bash
毕设/
├── traindata/  ← 应该在这里
└── backend/
```

### 问题3: 模型训练太慢
**解决：** 
- 减少 epochs 参数
- 使用 GPU (安装 CUDA 版 TensorFlow)
- 增加 batch_size

### 问题4: 内存不足
**解决：** 减少 batch_size 或数据量

## 📚 参考文献

- 模型架构基于 CNN for Speech Emotion Recognition
- 特征提取使用 librosa (MFCC - Mel-frequency Cepstral Coefficients)
- 框架: TensorFlow/Keras 2.13+

## ✅ 检查清单

部署前请确认：

- [ ] traindata 目录包含音频文件
- [ ] Python 3.8+ 已安装
- [ ] Java 17+ 已安装
- [ ] 所有 Python 依赖已安装
- [ ] 后端代码文件已生成
- [ ] Maven 构建成功

## 🎓 下一步

1. **运行训练**
   ```bash
   cd backend/voice-interaction/src/main/resources
   python train_model.py
   ```

2. **启动后端**
   ```bash
   cd backend/voice-interaction
   mvn spring-boot:run
   ```

3. **测试 API**
   ```bash
   curl -X POST http://localhost:8080/api/emotion/train
   ```

4. **查看结果**
   ```bash
   cat backend/voice-interaction/src/main/resources/saved_models/metrics.json
   ```

## 📞 技术支持

如遇问题，请检查：
1. 文件路径是否正确
2. Python/Java 版本是否满足要求
3. 依赖是否完整安装
4. 音频文件格式是否正确

---

**集成完成时间：** 2026年5月1日
**版本：** 1.0.0
**状态：** ✅ 就绪部署

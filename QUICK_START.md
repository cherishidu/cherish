# 快速开始指南

## 1. 安装Python依赖

```bash
# 进入后端资源目录
cd backend/voice-interaction/src/main/resources

# 安装依赖
pip install -r requirements.txt
```

## 2. 训练模型

### 方式A: 直接运行Python脚本

```bash
cd backend/voice-interaction/src/main/resources

# 运行训练脚本
python train_model.py
```

这个脚本会：
1. ✓ 加载 `traindata` 目录中的所有音频文件
2. ✓ 提取MFCC特征
3. ✓ 分割训练集/测试集（80/20）
4. ✓ 构建CNN模型
5. ✓ 训练模型（100个epoch）
6. ✓ 保存模型到 `saved_models/`
7. ✓ 计算性能指标
8. ✓ 输出混淆矩阵、准确率、精确率、召回率、F1值

### 方式B: 通过Java REST API

1. 启动后端应用：
```bash
cd backend/voice-interaction
mvn spring-boot:run
```

2. 调用训练API：
```bash
curl -X POST http://localhost:8080/api/emotion/train
```

## 3. 查看性能指标

### 方式A: 查看JSON文件

```bash
cat backend/voice-interaction/src/main/resources/saved_models/metrics.json
```

### 方式B: 通过REST API获取

```bash
# 获取完整指标
curl http://localhost:8080/api/emotion/metrics

# 获取摘要
curl http://localhost:8080/api/emotion/summary

# 获取模型目录路径
curl http://localhost:8080/api/emotion/model-dir
```

## 4. 模型输出说明

### metrics.json 文件格式

```json
{
  "confusion_matrix": [
    [列0, 列1, 列2, ...],
    [列0, 列1, 列2, ...],
    ...
  ],
  "accuracy": 0.85,
  "precision": 0.84,
  "recall": 0.85,
  "f1_score": 0.84,
  "classes": ["happy", "sad", "surprised", "angry"],
  "classification_report": {
    "happy": {
      "precision": 0.87,
      "recall": 0.88,
      "f1-score": 0.875,
      "support": 20
    },
    ...
  }
}
```

### 性能指标解释

- **混淆矩阵**: 显示预测准确性的矩阵
- **准确率 (Accuracy)**: 总体预测正确率
- **精确率 (Precision)**: 预测为正类中的实际正类比例
- **召回率 (Recall)**: 实际正类中被预测为正类的比例
- **F1值**: 精确率和召回率的调和平均数

## 5. 文件位置参考

```
毕设/
├── traindata/                          # 训练数据目录
│   ├── 00026029e0--64991b6eef.../
│   │   ├── euphoric.wav
│   │   ├── joyfully.wav
│   │   ├── sad.wav
│   │   └── surprised.wav
│   └── ...
│
├── backend/voice-interaction/src/main/resources/
│   ├── emotion_model.py                # 模型核心代码
│   ├── train_model.py                  # 训练脚本
│   ├── evaluate_model.py               # 评估脚本
│   ├── requirements.txt                # Python依赖
│   └── saved_models/                   # 模型文件目录
│       ├── Emotion_Voice_Detection_Model.h5
│       ├── label_encoder.npy
│       └── metrics.json
│
└── backend/
    ├── voice-interaction/src/main/java/com/childcare/voice/
    │   ├── controller/
    │   │   └── EmotionRecognitionController.java
    │   └── service/
    │       └── EmotionRecognitionService.java
    │
    └── EMOTION_MODEL_README.md
```

## 6. 常见问题解决

### Q: 运行train_model.py时报错 "No module named 'emotion_model'"
**A:** 确保你在正确的目录运行：
```bash
cd backend/voice-interaction/src/main/resources
python train_model.py
```

### Q: 找不到traindata目录
**A:** traindata必须在项目根目录中。检查路径：
```bash
毕设/traindata/  ← 应该在这里
```

### Q: 模型训练太慢
**A:** 
- 减少epochs数（在train_model.py中修改）
- 使用GPU版TensorFlow
- 减少batch_size（会增加训练时间但减少内存占用）

### Q: 想要修改训练参数
**A:** 编辑 `train_model.py` 中的以下行：
```python
model.train(epochs=100, batch_size=16, verbose=1)
```

### Q: 如何使用其他样本进行预测
**A:** 参考emotion_model.py中的predict()方法，可以编写自己的预测脚本。

## 7. 性能指标解读示例

假设模型返回：
```json
{
  "accuracy": 0.85,
  "precision": 0.84,
  "recall": 0.85,
  "f1_score": 0.84,
  "classes": ["happy", "sad", "surprised", "angry"]
}
```

**解释：**
- 模型在85%的情况下正确识别情感
- 平均来说，预测为某个情感的样本中，84%确实属于该情感
- 在所有属于某个情感的样本中，平均85%被正确识别
- F1值为0.84，综合评分较好

## 8. 后续优化建议

1. **增加训练数据**: 收集更多不同情感的音频样本
2. **数据增强**: 使用pitch shifting、time stretching等技术扩增数据
3. **调整模型架构**: 尝试更复杂的模型结构（LSTM、Attention等）
4. **超参数优化**: 调整学习率、Dropout率、层数等
5. **交叉验证**: 使用k-fold交叉验证获得更稳定的评估结果

## 9. 部署建议

### Java后端部署：
```bash
# 打包应用
mvn clean package

# 运行JAR文件
java -jar target/voice-interaction-1.0.0.jar
```

### Python模型部署：
- 将整个saved_models目录上传到生产环境
- 确保生产环境安装了requirements.txt中的所有依赖
- 考虑使用Docker容器化部署

## 10. 联系与支持

如有问题，请检查：
1. traindata目录中的音频文件格式和标签
2. Python版本（建议3.8+）
3. TensorFlow版本兼容性
4. 是否安装了所有依赖

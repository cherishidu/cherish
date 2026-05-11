# 🚀 快速命令参考

## 安装与设置

```bash
# 1. 安装Python依赖
cd backend/voice-interaction/src/main/resources
pip install -r requirements.txt

# 2. 验证依赖安装
python -c "import tensorflow; import librosa; print('✓ 依赖OK')"
```

## 训练模型

```bash
# 选项1: 完整训练脚本 (推荐首次使用)
python train_model.py

# 选项2: 快速版本 (自动查找traindata)
python quick_train.py

# 选项3: 自定义路径
python emotion_model.py  # 编辑内部路径后运行
```

## 查看结果

```bash
# 查看JSON格式的指标
type saved_models\metrics.json

# 或使用cat命令
cat saved_models/metrics.json

# 查看所有生成的文件
dir saved_models
```

## 后端相关

```bash
# 1. 编译后端项目
cd backend/voice-interaction
mvn clean compile

# 2. 构建JAR包
mvn clean package

# 3. 运行后端应用
mvn spring-boot:run

# 或使用JAR包运行
java -jar target/voice-interaction-1.0.0.jar
```

## REST API 调用

```bash
# 1. 训练模型
curl -X POST http://localhost:8080/api/emotion/train

# 2. 获取完整指标
curl http://localhost:8080/api/emotion/metrics

# 3. 获取摘要
curl http://localhost:8080/api/emotion/summary

# 4. 获取模型目录
curl http://localhost:8080/api/emotion/model-dir
```

## 文件检查

```bash
# 检查训练数据
dir traindata /s

# 检查模型文件是否存在
dir backend\voice-interaction\src\main\resources\saved_models

# 检查Python脚本
dir backend\voice-interaction\src\main\resources\*.py

# 检查Java文件
dir backend\voice-interaction\src\main\java\com\childcare\voice\*\*.java
```

## 故障排查

```bash
# 检查Python版本
python --version   # 应该是 3.8+

# 检查pip
pip --version

# 检查Java版本
java -version      # 应该是 17+

# 检查Maven
mvn --version      # 应该是 3.6+

# 测试librosa
python -c "import librosa; print('librosa OK')"

# 测试TensorFlow
python -c "import tensorflow as tf; print(tf.__version__)"
```

## 性能指标说明 (速查表)

| 指标 | 英文名 | 范围 | 含义 |
|------|--------|------|------|
| 准确率 | Accuracy | 0-1 | 总体预测正确率 |
| 精确率 | Precision | 0-1 | 预测正确率 |
| 召回率 | Recall | 0-1 | 识别覆盖率 |
| F1值 | F1 Score | 0-1 | 综合评分 |
| 混淆矩阵 | Confusion Matrix | - | 各类别预测准确度 |

## 数据格式

```
traindata/
├── 用户ID/
│   ├── euphoric.wav      (快乐)
│   ├── joyfully.wav      (愉悦)
│   ├── sad.wav           (悲伤)
│   └── surprised.wav     (惊讶)
```

支持格式: .wav, .mp3, .flac, .ogg

## 关键文件位置

| 文件 | 路径 |
|------|------|
| 模型代码 | `backend/voice-interaction/src/main/resources/emotion_model.py` |
| 训练脚本 | `backend/voice-interaction/src/main/resources/train_model.py` |
| 快速脚本 | `backend/voice-interaction/src/main/resources/quick_train.py` |
| 依赖列表 | `backend/voice-interaction/src/main/resources/requirements.txt` |
| 生成的指标 | `backend/voice-interaction/src/main/resources/saved_models/metrics.json` |
| Java服务 | `backend/voice-interaction/src/main/java/com/childcare/voice/service/EmotionRecognitionService.java` |
| Java控制器 | `backend/voice-interaction/src/main/java/com/childcare/voice/controller/EmotionRecognitionController.java` |
| 技术文档 | `backend/EMOTION_MODEL_README.md` |
| 快速指南 | `QUICK_START.md` |
| 部署指南 | `DEPLOYMENT_GUIDE.md` |

## 环境变量设置 (可选)

```bash
# Windows PowerShell
$env:PYTHONPATH = "backend\voice-interaction\src\main\resources"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:MAVEN_HOME = "C:\Program Files\Apache\maven"

# Linux/Mac
export PYTHONPATH="backend/voice-interaction/src/main/resources"
export JAVA_HOME="/usr/lib/jvm/java-17-openjdk"
export MAVEN_HOME="/usr/share/maven"
```

## 一键启动流程

### 开发环境

```bash
# 1. 进入项目根目录
cd E:\乱七八糟\大四\杨潇林三大件\毕设

# 2. 安装依赖
cd backend\voice-interaction\src\main\resources
pip install -r requirements.txt

# 3. 训练模型
python train_model.py

# 4. 启动后端 (新终端)
cd ..\..\..\..\..\..
cd backend\voice-interaction
mvn spring-boot:run

# 5. 测试API (新终端)
curl http://localhost:8080/api/emotion/metrics
```

### 生产环境

```bash
# 1. 构建
mvn clean package

# 2. 运行
java -jar target/voice-interaction-1.0.0.jar

# 3. 验证
curl http://server:8080/api/emotion/metrics
```

## 调试技巧

```bash
# 启用Python详细输出
python -u train_model.py

# 显示完整的错误堆栈
python -c "import traceback; exec(open('train_model.py').read())"

# 检查模型文件大小
ls -lh backend/voice-interaction/src/main/resources/saved_models/

# 监控进程资源使用 (Windows)
tasklist /FI "IMAGENAME eq python.exe"

# 监控进程资源使用 (Linux)
ps aux | grep python
```

## 常用Python命令

```python
# 导入模型
from emotion_model import EmotionRecognitionModel

# 创建实例
model = EmotionRecognitionModel()

# 加载数据
df = model.load_data('path/to/traindata')

# 查看数据大小
print(len(df))

# 准备数据
model.prepare_data(df)

# 构建模型
model.build_model()

# 训练模型
history = model.train(epochs=100)

# 预测
predictions = model.predict()

# 获取指标
metrics = model.calculate_metrics()

# 保存模型
model.save_model('saved_models')
```

## 常用Java代码

```java
// 注入服务
@Autowired
private EmotionRecognitionService emotionService;

// 训练模型
Map<String, Object> result = emotionService.trainModel();

// 获取指标
Map<String, Object> metrics = emotionService.loadMetrics();

// 获取摘要
String summary = emotionService.getMetricsSummary();

// 获取模型目录
String modelDir = emotionService.getModelSaveDir();
```

## 日志查看

```bash
# 查看Spring Boot日志
tail -f logs/application.log

# 查看Python训练日志
tail -f logs/training.log

# 实时查看输出 (PowerShell)
Get-Content logs/training.log -Wait
```

## 清理和重置

```bash
# 删除生成的模型
rm backend\voice-interaction\src\main\resources\saved_models\*

# 清理Python缓存
rm -r __pycache__ *.pyc

# 清理Maven构建
mvn clean

# 恢复初始状态
git clean -fdx  # 如果使用Git
```

## 性能调优命令

```bash
# 使用GPU训练 (需要CUDA环境)
# 自动：TensorFlow会自动检测GPU

# 减少内存占用
python quick_train.py  # 使用较小batch size

# 加快训练
# 编辑emotion_model.py中的超参数：
# - 减少epochs
# - 增加batch_size
# - 使用更大的学习率

# 监控训练进度
# 查看terminal输出或loss曲线
```

---

**💡 提示:** 将此文件标签页打开，方便快速查询命令！

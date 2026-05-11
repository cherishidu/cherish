#!/usr/bin/env python3
"""
情感识别模型评估脚本
用于加载已训练的模型并生成性能指标
"""

import sys
import os
import numpy as np
from pathlib import Path
import json

# 模型导入
try:
    from emotion_model import EmotionRecognitionModel
except ImportError:
    print("错误: 无法导入 emotion_model 模块")
    print("请确保 emotion_model.py 在当前目录")
    sys.exit(1)


def main():
    """主程序入口"""
    
    print("="*60)
    print("情感识别模型评估")
    print("="*60)
    
    # 配置路径
    script_dir = Path(__file__).parent
    model_dir = script_dir / 'saved_models'
    data_dir = script_dir.parent.parent.parent.parent / 'traindata'
    model_path = model_dir / 'Emotion_Voice_Detection_Model.h5'
    metrics_path = model_dir / 'metrics.json'
    
    print(f"\n脚本目录: {script_dir}")
    print(f"模型目录: {model_dir}")
    print(f"数据目录: {data_dir}")
    
    # 检查模型文件
    if not model_path.exists():
        print(f"\n❌ 错误: 模型文件不存在 - {model_path}")
        print("请先运行 train_model.py 来训练模型")
        return 1
    
    # 检查数据目录
    if not data_dir.exists():
        print(f"\n❌ 错误: 数据目录不存在 - {data_dir}")
        return 1
    
    try:
        print("\n" + "="*60)
        print("步骤 1/5: 初始化模型...")
        print("="*60)
        model = EmotionRecognitionModel()
        print("✓ 模型初始化成功")
        
        print("\n" + "="*60)
        print("步骤 2/5: 加载训练数据...")
        print("="*60)
        df = model.load_data(str(data_dir))
        print(f"✓ 成功加载 {len(df)} 个音频样本")
        
        print("\n" + "="*60)
        print("步骤 3/5: 准备数据集...")
        print("="*60)
        model.prepare_data(df, test_size=0.2)
        print("✓ 数据集准备完成")
        
        print("\n" + "="*60)
        print("步骤 4/5: 加载已训练的模型...")
        print("="*60)
        model.load_model(str(model_path))
        print(f"✓ 模型已加载: {model_path}")
        
        print("\n" + "="*60)
        print("步骤 5/5: 计算性能指标...")
        print("="*60)
        metrics = model.calculate_metrics()
        print("✓ 性能指标计算完成")
        
        # 保存指标
        print("\n保存指标到文件...")
        model.save_metrics(str(metrics_path))
        print(f"✓ 指标已保存到 {metrics_path}")
        
        # 打印摘要
        print("\n" + "="*60)
        model.print_summary()
        
        # 显示详细指标
        print("\n" + "="*60)
        print("详细指标JSON:")
        print("="*60)
        print(json.dumps(metrics, indent=2, ensure_ascii=False))
        
        return 0
        
    except Exception as e:
        print(f"\n❌ 发生错误: {e}")
        import traceback
        traceback.print_exc()
        return 1


if __name__ == '__main__':
    sys.exit(main())

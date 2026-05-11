#!/usr/bin/env python3
"""
简化版情感识别模型训练脚本
自动检测数据目录并生成性能指标
"""

import os
import sys
from pathlib import Path

def find_traindata_dir():
    """自动查找traindata目录"""
    # 尝试多个可能的位置
    possible_paths = [
        Path(__file__).parent.parent.parent.parent.parent / 'traindata',  # 从resources目录出发
        Path('.') / 'traindata',                                           # 当前目录
        Path('..') / '..') / '..') / '..') / 'traindata',                 # 相对路径
    ]
    
    for path in possible_paths:
        if path.exists():
            return path
    
    return None

def main():
    """主函数"""
    print("="*60)
    print("Speech-Emotion模型 - 快速版训练脚本")
    print("="*60)
    
    # 查找traindata目录
    traindata_dir = find_traindata_dir()
    if not traindata_dir:
        print("\n❌ 错误: 找不到traindata目录")
        print("请确保traindata目录在项目根目录中")
        return 1
    
    print(f"\n✓ 找到数据目录: {traindata_dir}")
    
    # 设置脚本所在目录为当前工作目录
    script_dir = Path(__file__).parent
    os.chdir(script_dir)
    sys.path.insert(0, str(script_dir))
    
    print(f"✓ 脚本目录: {script_dir}")
    
    try:
        # 导入模型类
        print("\n[1/4] 导入模型模块...")
        from emotion_model import EmotionRecognitionModel
        print("✓ 模型模块已加载")
        
        # 创建模型实例
        print("\n[2/4] 初始化模型...")
        model = EmotionRecognitionModel()
        
        # 加载和处理数据
        print(f"\n[3/4] 加载数据 (来自: {traindata_dir})...")
        df = model.load_data(str(traindata_dir))
        print(f"✓ 加载 {len(df)} 个样本")
        
        # 准备数据
        print("\n准备训练集/测试集 (80/20分割)...")
        model.prepare_data(df, test_size=0.2)
        print("✓ 数据已准备")
        
        # 构建和训练模型
        print("\n构建模型...")
        model.build_model()
        
        print("\n训练模型 (100 epochs)...")
        print("(这需要数分钟...)\n")
        model.train(epochs=100, batch_size=16, verbose=1)
        print("\n✓ 训练完成")
        
        # 保存模型
        print("\n[4/4] 保存模型...")
        model_dir = script_dir / 'saved_models'
        model_dir.mkdir(parents=True, exist_ok=True)
        model.save_model(str(model_dir))
        print(f"✓ 模型已保存到 {model_dir}")
        
        # 计算指标
        print("\n计算性能指标...")
        metrics = model.calculate_metrics()
        print("✓ 指标已计算")
        
        # 保存指标
        print("\n保存指标到JSON文件...")
        metrics_file = model_dir / 'metrics.json'
        model.save_metrics(str(metrics_file))
        print(f"✓ 指标已保存到 {metrics_file}")
        
        # 打印摘要
        model.print_summary()
        
        print("\n" + "="*60)
        print("🎉 完成！")
        print("="*60)
        print(f"模型文件: {model_dir}")
        print(f"指标文件: {metrics_file}")
        print("\n可以查看metrics.json获取详细指标:")
        print(f"  cat {metrics_file}")
        
        return 0
        
    except Exception as e:
        print(f"\n❌ 错误: {e}")
        import traceback
        traceback.print_exc()
        return 1

if __name__ == '__main__':
    sys.exit(main())

#!/usr/bin/env python3
"""
单音频情感预测脚本

用法示例:
python predict_audio.py --audio "E:\\path\\to\\sample.wav"
python predict_audio.py --audio "E:\\path\\to\\sample.wav" --topk 5
"""

import argparse
import sys
from pathlib import Path
import numpy as np
import json

try:
    from emotion_model import EmotionRecognitionModel
except ImportError:
    print("错误: 无法导入 emotion_model.py，请在脚本目录下运行。")
    sys.exit(1)


def _prepare_input(feature: np.ndarray) -> np.ndarray:
    """
    将单条特征处理为模型输入:
    - 2D特征: (H, W) -> (1, H, W, 1)
    - 1D特征: (D,) -> (1, D, 1)
    并做单样本标准化，保证数值稳定。
    """
    x = feature.astype(np.float32)
    x = (x - float(np.mean(x))) / (float(np.std(x)) + 1e-6)

    if x.ndim == 2:
        return np.expand_dims(np.expand_dims(x, axis=0), axis=-1)
    if x.ndim == 1:
        return np.expand_dims(x, axis=(0, -1))

    raise ValueError(f"不支持的特征维度: {x.shape}")


def main():
    parser = argparse.ArgumentParser(description="加载已训练模型，对单音频做情感预测")
    default_audio = Path(__file__).parent.parent.parent.parent / "testdata" / "test.wav"
    parser.add_argument(
        "--audio",
        default=str(default_audio),
        help="待预测音频路径（wav/mp3/flac/ogg），默认 backend/voice-interaction/testdata/test.wav"
    )
    parser.add_argument("--model-dir", default=str(Path(__file__).parent / "saved_models"),
                        help="模型目录，默认 src/main/resources/saved_models")
    parser.add_argument("--topk", type=int, default=3, help="输出前K个候选类别")
    parser.add_argument("--json", action="store_true", help="以JSON_RESULT前缀输出结构化结果")
    args = parser.parse_args()

    audio_path = Path(args.audio)
    model_dir = Path(args.model_dir)
    model_path = model_dir / "Emotion_Voice_Detection_Model.h5"
    label_path = model_dir / "label_encoder.npy"

    if not audio_path.exists():
        print(f"错误: 音频文件不存在: {audio_path}")
        return 1
    if not model_path.exists():
        print(f"错误: 模型文件不存在: {model_path}")
        return 1
    if not label_path.exists():
        print(f"错误: 标签文件不存在: {label_path}")
        return 1

    try:
        model = EmotionRecognitionModel(feature_mode="logmel_2d", model_variant="cnn2d")
        model.load_model(str(model_path))
        classes = np.load(label_path, allow_pickle=True)

        feature = model.extract_features_from_audio(str(audio_path))
        if feature is None:
            print("错误: 特征提取失败，请检查音频内容或格式。")
            return 1

        x = _prepare_input(feature)
        probs = model.model.predict(x, verbose=0)[0]

        if probs.ndim != 1:
            print(f"错误: 模型输出维度异常: {probs.shape}")
            return 1
        if len(classes) != len(probs):
            print(f"错误: 标签数量({len(classes)})与模型输出维度({len(probs)})不一致")
            return 1

        topk = max(1, min(int(args.topk), len(classes)))
        top_idx = np.argsort(probs)[::-1][:topk]

        best_idx = int(top_idx[0])
        best_label = str(classes[best_idx])
        best_conf = float(probs[best_idx])

        print("=" * 60)
        print("单音频情感预测结果")
        print("=" * 60)
        print(f"音频: {audio_path}")
        print(f"预测: {best_label}")
        print(f"置信度: {best_conf:.4f}")
        print("-" * 60)
        print(f"Top-{topk}:")
        for rank, idx in enumerate(top_idx, start=1):
            print(f"{rank}. {classes[int(idx)]}: {float(probs[int(idx)]):.4f}")
        print("=" * 60)

        if args.json:
            payload = {
                "audio": str(audio_path),
                "label": best_label,
                "confidence": best_conf,
                "topk": [
                    {
                        "label": str(classes[int(idx)]),
                        "confidence": float(probs[int(idx)])
                    }
                    for idx in top_idx
                ]
            }
            print("JSON_RESULT:" + json.dumps(payload, ensure_ascii=False))
        return 0

    except Exception as e:
        print(f"错误: 预测失败: {e}")
        import traceback
        traceback.print_exc()
        return 1


if __name__ == "__main__":
    sys.exit(main())

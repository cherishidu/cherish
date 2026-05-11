import argparse
import json
import os
import sys

# TextRank4ZH uses networkx.from_numpy_matrix, removed in new networkx.
try:
    import networkx as nx
    if not hasattr(nx, "from_numpy_matrix") and hasattr(nx, "from_numpy_array"):
        nx.from_numpy_matrix = nx.from_numpy_array
except Exception:
    pass


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--text", required=True, help="input text")
    parser.add_argument("--topk", type=int, default=8, help="keyword count")
    parser.add_argument("--textrank-dir", required=True, help="TextRank4ZH project directory")
    parser.add_argument("--mode", choices=["keywords", "segments"], default="keywords", help="run mode")
    parser.add_argument("--sentence-min-len", type=int, default=2, help="min length of sentence in summary")
    args = parser.parse_args()

    text_rank_dir = os.path.abspath(args.textrank_dir)
    if text_rank_dir not in sys.path:
        sys.path.insert(0, text_rank_dir)

    try:
        from textrank4zh import TextRank4Keyword, TextRank4Sentence
    except Exception as ex:
        print(f"load textrank4zh failed: {ex}")
        sys.exit(2)

    text = (args.text or "").strip()
    if not text:
        empty_payload = {"keywords": []} if args.mode == "keywords" else {"segments": []}
        print("JSON_RESULT:" + json.dumps(empty_payload, ensure_ascii=False))
        return

    if args.mode == "keywords":
        tr4w = TextRank4Keyword()
        tr4w.analyze(text=text, lower=True, window=2)
        words = tr4w.get_keywords(num=max(1, args.topk), word_min_len=1)
        keywords = [w.word for w in words if getattr(w, "word", None)]
        print("JSON_RESULT:" + json.dumps({"keywords": keywords}, ensure_ascii=False))
        return

    tr4s = TextRank4Sentence()
    tr4s.analyze(text=text, lower=True, source="all_filters")
    sentences = [s.strip() for s in (tr4s.sentences or []) if s and s.strip()]
    if not sentences:
        print("JSON_RESULT:" + json.dumps({"segments": []}, ensure_ascii=False))
        return

    key_sentence_count = min(max(1, args.topk), len(sentences))
    key_sentences = tr4s.get_key_sentences(
        num=key_sentence_count,
        sentence_min_len=max(1, args.sentence_min_len),
    )
    score_by_index = {}
    for item in key_sentences:
        idx = int(getattr(item, "index", -1))
        weight = float(getattr(item, "weight", 0.0))
        if idx >= 0:
            score_by_index[idx] = weight

    segments = []
    for idx, sentence in enumerate(sentences):
        segments.append({
            "index": idx + 1,
            "text": sentence,
            "score": score_by_index.get(idx, 0.0),
        })

    print("JSON_RESULT:" + json.dumps({"segments": segments}, ensure_ascii=False))


if __name__ == "__main__":
    main()

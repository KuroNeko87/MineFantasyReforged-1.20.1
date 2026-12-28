#!/usr/bin/env python3
"""Ponder scene texts (RP). The English texts are written once, in the scene code (compat/ponder); this module reads
them back in the order Ponder numbers them, so en_us.json can carry them without a second copy to keep in step.

Ponder looks texts up as <namespace>.ponder.<scene>.header (scene.title) and <namespace>.ponder.<scene>.text_<n>
(every .text("...") of the scene, counted from 1 in program order). Used by tools/convert_assets.py (writes them into
en_us.json) and tools/preflight.py check P (compares). Run alone to print the entries:

    python3 tools/ponder_lang.py

Rules the parser relies on (and reports when broken): one storyboard per method, texts as single string literals,
no texts inside loops or conditions, no '%' (the texts go through Minecraft's formatter).
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
PONDER_JAVA = os.path.join(ROOT, "src", "main", "java", "minefantasy", "mfr", "compat", "ponder")
MODID = "minefantasyreforged"
LITERAL = r'"((?:[^"\\]|\\.)*)"'
METHOD = re.compile(r"public static void (\w+)\(SceneBuilder (\w+), SceneBuildingUtil \w+\)\s*\{")


def _unescape(s):
    return re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t"}.get(m.group(1), m.group(1)), s)


def _body(src, start):
    depth, i = 1, start
    while depth and i < len(src):
        depth += {"{": 1, "}": -1}.get(src[i], 0)
        i += 1
    return src[start:i - 1]


def scenes():
    """[(file, method, scene_id, title, [texts], [problems])] for every storyboard method under compat/ponder"""
    out = []
    for path in sorted(glob.glob(os.path.join(PONDER_JAVA, "**", "*.java"), recursive=True)):
        src = open(path, encoding="utf-8").read()
        rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
        for m in METHOD.finditer(src):
            body, var = _body(src, m.end()), m.group(2)
            problems = []
            titles = re.findall(rf"\b{var}\.title\(\s*{LITERAL}\s*,\s*{LITERAL}\s*\)", body)
            if len(titles) != 1:
                problems.append(f"{m.group(1)}: {len(titles)} scene titles (exactly one {var}.title(\"id\", \"Title\") expected)")
            texts = [_unescape(t) for t in re.findall(rf"\.text\(\s*{LITERAL}\s*\)", body)]
            if len(texts) != len(re.findall(r"\.text\(", body)):
                problems.append(f"{m.group(1)}: a .text(...) that is not a single string literal")
            if re.search(r"\b(for|while|if|switch)\s*\(", body):
                problems.append(f"{m.group(1)}: loop or condition in a storyboard (the text numbering would not be static)")
            title = _unescape(titles[0][1]) if titles else None
            problems += [f"{m.group(1)}: '%' in a text: {t!r}" for t in texts + ([title] if title else []) if "%" in t]
            out.append((rel, m.group(1), titles[0][0] if titles else None, title, texts, problems))
    return out


def lang_entries():
    """{key: English text} for every scene, and the list of problems"""
    entries, problems = {}, []
    for rel, method, scene_id, title, texts, probs in scenes():
        problems += [f"{rel}: {p}" for p in probs]
        if not scene_id:
            continue
        prefix = f"{MODID}.ponder.{scene_id}."
        if prefix + "header" in entries:
            problems.append(f"{rel}: scene id {scene_id} used twice")
        entries[prefix + "header"] = title
        for i, text in enumerate(texts, 1):
            entries[f"{prefix}text_{i}"] = text
    return entries, problems


if __name__ == "__main__":
    e, p = lang_entries()
    print(json.dumps(e, indent=2, ensure_ascii=False))
    for line in p:
        print("PROBLEM", line)
    sys.exit(1 if p else 0)

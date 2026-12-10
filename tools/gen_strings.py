"""Writes res/values*/strings.xml from strings_data.py. English is the resource fallback (values/)."""
import os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from strings_data import LANGS, S

res = sys.argv[1]
FOLDER = {"en": "values", "de": "values-de", "zh": "values-zh", "hi": "values-hi", "es": "values-es", "fr": "values-fr",
          "ar": "values-ar", "bn": "values-bn", "pt": "values-pt", "ru": "values-ru", "ur": "values-ur"}

def esc(text):
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if text.startswith("@") or text.startswith("?"):
        text = "\\" + text
    return text

ref = {k: v[LANGS.index("en")] for k, v in S.items()}
for i, lang in enumerate(LANGS):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Generated from tools/strings_data.py. Edit the data file, not this file. -->", "<resources>"]
    for key, values in S.items():
        value = values[i]
        # Placeholders must match the English reference exactly (order may differ, set must not).
        want = sorted(re.findall(r"%\d\$[sd0-9]+", ref[key]))
        got = sorted(re.findall(r"%\d\$[sd0-9]+", value))
        assert want == got, (lang, key, want, got)
        lines.append('    <string name="%s">%s</string>' % (key, esc(value)))
    lines.append("</resources>")
    folder = os.path.join(res, FOLDER[lang])
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "strings.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
print(len(S), "strings x", len(LANGS), "languages")

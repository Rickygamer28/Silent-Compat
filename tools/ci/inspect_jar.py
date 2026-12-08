"""Print a summary of a mod jar: mods.toml, every data/asset path grouped, and the text of selected JSON files."""
import json
import re
import sys
import zipfile
from collections import defaultdict

jar, show = sys.argv[1], re.compile(sys.argv[2]) if len(sys.argv) > 2 else None
z = zipfile.ZipFile(jar)
names = z.namelist()
print("=" * 30, jar)
for n in names:
    if n.endswith("mods.toml"):
        print(z.read(n).decode("utf-8", "ignore")[:3000])
groups = defaultdict(list)
for n in names:
    if n.endswith("/"):
        continue
    parts = n.split("/")
    key = "/".join(parts[:4]) if parts[0] in ("data", "assets") else "/".join(parts[:-1])
    groups[key].append(parts[-1])
for k in sorted(groups):
    v = groups[k]
    print(f"{k} ({len(v)}): {' '.join(sorted(v)[:60])}{' ...' if len(v) > 60 else ''}")
if show:
    for n in names:
        if show.search(n) and n.endswith((".json", ".toml", ".mcmeta")):
            try:
                print("----", n)
                print(z.read(n).decode("utf-8", "ignore")[:2500])
            except Exception as e:
                print("ERR", e)

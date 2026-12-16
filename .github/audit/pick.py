# Temporary (ci/audit-menus): from a uiautomator dump, the centre of the button a new user would press next.
import re
import sys
import xml.etree.ElementTree as ET

FORWARD = re.compile(
    r"^(далее|далі|продолжить|продовжити|начать|почати|next|continue|start|get started|готово|done|ok|ок|"
    r"понятно|зрозуміло|разрешить|дозволити|allow|while using the app|только во время|лише під час|"
    r"установить по умолчанию|встановити за замовчуванням|set as default|по умолчанию|за замовчуванням|"
    r"пропустить|пропустити|skip|закрыть|закрити|close)$", re.I)
seen = set(sys.argv[2:])
root = ET.parse(sys.argv[1]).getroot()
best = None
for node in root.iter("node"):
    words = (node.get("text") or node.get("content-desc") or "").strip()
    if not words or not FORWARD.match(words) or words in seen:
        continue
    m = re.findall(r"\d+", node.get("bounds", ""))
    if len(m) != 4:
        continue
    x1, y1, x2, y2 = map(int, m)
    rank = 0 if not re.match(r"пропуст|skip|закр|close", words, re.I) else 1
    if best is None or rank < best[0]:
        best = (rank, (x1 + x2) // 2, (y1 + y2) // 2, words)
if best:
    print(best[1], best[2], best[3].replace(" ", "_"))

"""Find a node in a uiautomator dump read from stdin.

    bugholov_tap.py WANT...   WANT is text:Label or id:viewId

Prints "x y" (the centre) of the first WANT, in the order given, that is on screen, or nothing.
"""
import re
import sys
import xml.etree.ElementTree as ET


def main() -> None:
    raw = sys.stdin.read()
    start = raw.find("<?xml")
    if start < 0:
        return
    try:
        root = ET.fromstring(raw[start:].strip())
    except ET.ParseError:
        return
    nodes = list(root.iter("node"))
    for want in sys.argv[1:]:
        kind, _, value = want.partition(":")
        for node in nodes:
            if kind == "text":
                hit = node.get("text") == value or node.get("content-desc") == value
            else:
                hit = node.get("resource-id", "").endswith(":id/" + value)
            if not hit:
                continue
            nums = [int(n) for n in re.findall(r"-?\d+", node.get("bounds", ""))]
            if len(nums) == 4:
                print((nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2)
                return


if __name__ == "__main__":
    main()

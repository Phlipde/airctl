"""Check that English (values/) and German (values-de/) string files define the same keys.

Run: py -I research/scripts/check_strings.py   (exit code 1 on a mismatch)
"""
import pathlib
import re
import sys

RES = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/res"
KEY = re.compile(r'<(?:string|plurals)\s+name="([^"]+)"')


def keys(folder: str) -> dict[str, set[str]]:
    return {f.name: set(KEY.findall(f.read_text(encoding="utf-8"))) for f in (RES / folder).glob("strings*.xml")}


def main() -> int:
    en, de = keys("values"), keys("values-de")
    bad = 0
    for name in sorted(en.keys() | de.keys()):
        missing_de, missing_en = en.get(name, set()) - de.get(name, set()), de.get(name, set()) - en.get(name, set())
        for k in sorted(missing_de):
            print(f"{name}: '{k}' missing in values-de"); bad += 1
        for k in sorted(missing_en):
            print(f"{name}: '{k}' missing in values"); bad += 1
    total = sum(len(v) for v in en.values())
    print(f"{total} keys in {len(en)} files, {bad} mismatches")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())

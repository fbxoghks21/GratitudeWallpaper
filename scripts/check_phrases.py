"""wallpapers/phrases.json 검사기.
문구 파일이 바뀔 때마다 GitHub Actions에서 자동으로 돌아요.
틀린 곳이 있으면 빨간 X와 함께 어디가 틀렸는지 알려 줍니다.
"""
import json
import sys

PATH = sys.argv[1] if len(sys.argv) > 1 else "wallpapers/phrases.json"
KINDS = ["gratitude", "comfort", "growth", "quotes"]
NAMES = {"gratitude": "감사인사", "comfort": "위로", "growth": "격려", "quotes": "명언"}
WHEN = {"morning", "day", "night", "mon", "fri", "weekend", "spring", "summer", "autumn", "winter"}
KEYS = {"ko", "vi", "when", "src_ko", "src_vi", "ref", "checked"}
MAX_KO, MAX_VI = 30, 70
GOOD_KO = 24  # 명언 말고는 이보다 길면 경고만 해요 (화면에서 짧을수록 잘 읽혀요)

errors, warns = [], []

try:
    data = json.load(open(PATH, encoding="utf-8"))
except json.JSONDecodeError as e:
    print(f"❌ 파일이 깨졌어요 ({e.lineno}번째 줄 {e.colno}번째 글자 근처): {e.msg}")
    print("   쉼표(,)나 따옴표(\")가 빠졌거나 남았는지 확인해 주세요.")
    sys.exit(1)

seen = {}
for kind in KINDS:
    items = data.get(kind)
    if not isinstance(items, list) or not items:
        errors.append(f"[{NAMES[kind]}] 목록이 없거나 비어 있어요")
        continue
    for i, x in enumerate(items, 1):
        where = f"[{NAMES[kind]} {i}번] "
        if not isinstance(x, dict):
            errors.append(where + "문구 형식이 아니에요")
            continue
        ko, vi = str(x.get("ko", "")).strip(), str(x.get("vi", "")).strip()
        where += f"'{ko or '(빈 문구)'}' "
        extra = set(x) - KEYS
        if extra:
            errors.append(where + f"모르는 항목이 있어요: {', '.join(sorted(extra))} (오타?)")
        if not ko:
            errors.append(where + "한국어가 비어 있어요")
        if not vi:
            errors.append(where + "베트남어 번역이 비어 있어요")
        if len(ko) > MAX_KO:
            errors.append(where + f"한국어가 너무 길어요 ({len(ko)}자, 최대 {MAX_KO}자)")
        elif kind != "quotes" and len(ko) > GOOD_KO:
            warns.append(where + f"조금 길어요 ({len(ko)}자, {GOOD_KO}자 이하를 권해요)")
        if len(vi) > MAX_VI:
            errors.append(where + f"베트남어가 너무 길어요 ({len(vi)}자, 최대 {MAX_VI}자)")
        w = x.get("when")
        if w is not None and w not in WHEN:
            errors.append(where + f"when 값 '{w}'이 틀렸어요 (가능: {', '.join(sorted(WHEN))})")
        key = ko.replace(" ", "")
        if key and key in seen:
            errors.append(where + f"중복이에요 — {seen[key]}랑 같아요")
        seen.setdefault(key, f"{NAMES[kind]} {i}번")
        sk, sv = x.get("src_ko"), x.get("src_vi")
        if bool(sk) != bool(sv):
            errors.append(where + "말한 사람이 한국어/베트남어 중 하나만 있어요")
        if sk:
            if not x.get("ref"):
                errors.append(where + "말한 사람이 있으면 출처(ref)도 꼭 적어야 해요")
            if x.get("checked") is not True:
                warns.append(where + "원문 확인 전이라 앱에 안 떠요 (확인 후 \"checked\": true)")
        if kind == "quotes" and not sk:
            warns.append(where + "명언인데 말한 사람이 없어요")

for w in warns:
    print("⚠️ " + w)
for e in errors:
    print("❌ " + e)
total = sum(len(data.get(k) or []) for k in KINDS)
if errors:
    print(f"\n문제 {len(errors)}개를 고쳐 주세요. (전체 {total}개 문구)")
    sys.exit(1)
print(f"✅ 통과! " + ", ".join(f"{NAMES[k]} {len(data[k])}" for k in KINDS) + f" (경고 {len(warns)}개)")

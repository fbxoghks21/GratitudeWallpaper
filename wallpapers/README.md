# 배경 목록 (index.json) 쓰는 법

앱은 열 때마다 이 폴더의 `index.json`을 받아 와요. 여기만 고치면 앱 업데이트 없이 배경이 바뀌어요.

## 항목 하나의 모양

```json
{
 "id": "paint_jejuma",
 "ko": "제주마",
 "vi": "Ngựa Jeju",
 "file": "paint_jejuma.jpg",
 "cat": "animal",
 "best": true,
 "free": true,
 "topic": "animal",
 "style": "art"
}
```

- `topic` (주제, 배경 탭 위쪽 칩. 꼭 넣기)
  - `animal` 동물 · `travel` 여행·명소(도시, 궁, 유명한 장소) · `space` 우주 · `pattern` 전통 문양(공예품, 무늬)
  - `flower` 꽃·식물 · `scenery` 풍경(일출, 노을, 바다, 눈 마을 등) · `people` 사람 · `env` 환경 · `future` 미래 · `myth` 신화(요괴·신화 속 존재)
  - 하나만 고르기. 사람과 동물이 함께 나오면 더 크게 보이는 쪽.
- `style` (화풍, 배경 탭 아래 작은 줄. 꼭 넣기)
  - `photo` 사진 · `art` 그림 · `najeon` 자개(나전칠기, 썬마이) · `anime` 애니(귀여운 일러스트 포함)
- `cat`: 예전 앱(3.6 이하)이 쓰는 분류예요. 지우지 말고 전처럼 넣어 두기 (photo / art / najeon / anime / animal).
- `best`: BEST 칩에 보일지. `free`: 광고 없이 바로 쓰는 기본 배경인지.

검수함(`review/queue.json`)의 `cat`을 옮길 때는 `style`로도 넣고(`animal`이면 그림체를 보고 art/anime/photo 중 하나), `topic`은 그림 내용을 보고 정해요. 환경 챕터는 모두 `topic: "env"`, 미래 챕터(fut_로 시작)는 모두 `topic: "future"`.

## 움직이는 배경 (topic: "live")
- 영상은 `live_<원래 id>_vN.mp4` (세로 720x1280 이상, H.264 Main, 소리 없음, 앱은 그대로 반복 재생만 해요. 480x854는 일부 폰에서 재생이 안 돼요), 대표 그림은 같은 이름의 `.jpg` (1080x1920).
- index.json 항목: `{"id": "live_…", "file": "live_…_vN.jpg", "video": "live_…_vN.mp4", "topic": "live", "style": 원래 화풍, …}`.
- 앱은 대표 그림만 먼저 받고, 영상은 미리보기·적용할 때 받아요 (데이터 절약). v3.12부터 보여요.
- 파일을 바꿀 땐 이름 끝 번호를 올려요 (`_v2` → `_v3`). 같은 이름이면 이미 받은 폰은 새 파일을 받지 않아요.
- 만들기 (2026-12-15부터): 힉스필드 영상에서 반복이 매끄럽게 이어지도록 미리 다듬은 파일만 넣어요. 방법은 둘 중 하나:
  1. 가장 비슷한 두 장면을 찾아 그 사이만 잘라 쓰고, 이음매만 짧게(약 12~36프레임) 겹쳐 잇기
  2. 앞으로 재생한 뒤 거꾸로 재생해 붙이기 (눈·꼬리처럼 겹치면 두 겹으로 보이는 움직임에 좋아요)
  다듬은 파일과 장면별 방법은 `/mnt/project-files/motion-pick/fixed/README.md`. 예전처럼 끝·처음 1초를 통째로 겹치는 xfade는 쓰지 않아요 (사슴 같은 움직이는 주인공이 두 겹으로 보여요).

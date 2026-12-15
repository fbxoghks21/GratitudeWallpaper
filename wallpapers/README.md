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
  - `flower` 꽃·식물 · `scenery` 풍경(일출, 노을, 바다, 눈 마을 등) · `people` 사람 · `env` 환경 · `future` 미래
  - 하나만 고르기. 사람과 동물이 함께 나오면 더 크게 보이는 쪽.
- `style` (화풍, 배경 탭 아래 작은 줄. 꼭 넣기)
  - `photo` 사진 · `art` 그림 · `najeon` 자개(나전칠기, 썬마이) · `anime` 애니(귀여운 일러스트 포함)
- `cat`: 예전 앱(3.6 이하)이 쓰는 분류예요. 지우지 말고 전처럼 넣어 두기 (photo / art / najeon / anime / animal).
- `best`: BEST 칩에 보일지. `free`: 광고 없이 바로 쓰는 기본 배경인지.

검수함(`review/queue.json`)의 `cat`을 옮길 때는 `style`로도 넣고(`animal`이면 그림체를 보고 art/anime/photo 중 하나), `topic`은 그림 내용을 보고 정해요. 환경 챕터는 모두 `topic: "env"`, 미래 챕터(fut_로 시작)는 모두 `topic: "future"`.

## 움직이는 배경 (topic: "live")
- 영상은 `live_<원래 id>.mp4` (세로, 소리 없음, 끝과 처음이 이어지게 1초 겹쳐 4초로 만든 것), 대표 그림은 영상 첫 장면을 1080x1920으로 키운 `live_<원래 id>.jpg`.
- index.json 항목: `{"id": "live_…", "file": "live_….jpg", "video": "live_….mp4", "topic": "live", "style": 원래 화풍, …}`.
- 앱은 대표 그림만 먼저 받고, 영상은 미리보기·적용할 때 받아요 (데이터 절약). v3.12부터 보여요.
- 만들기: 힉스필드 영상 → `ffmpeg -i in.mp4 -filter_complex "[0:v]trim=1:5.04,setpts=PTS-STARTPTS[a];[0:v]trim=0:1,setpts=PTS-STARTPTS[b];[a][b]xfade=transition=fade:duration=1:offset=3,format=yuv420p[v]" -map "[v]" -an -c:v libx264 -crf 23 -movflags +faststart live_<id>.mp4`

# 요리 플러그인 설계 (데모 단계)

Purpur 26.2 / paper-api 26.2 / Java 25 / Gradle. 패키지 `pia.cooking`.

## 확정된 기획 결정
| 항목 | 결정 |
|---|---|
| 조리 시작 | 재료를 GUI 에 넣고 버튼을 눌러 시작 |
| 조리 시간 | 레시피마다 실시간 대기 (시작 시각 + 소요 시간으로 계산, 타이머 아님) |
| 레시피 불일치 | 실패작("정체불명의 요리")이 나오고 재료는 소모됨 |
| 조리 도구 | 데모: 냄비(pot), 프라이팬(frying_pan). 나중에 튀김기·도마·오븐·믹서기를 stations.yml 로 추가 |
| 도구 외형 | 리소스팩 커스텀 모델. 데모는 모델 ID 를 설정에 넣을 수 있게만, 없으면 바닐라 블록 |
| 도구 티어 | 없음 |
| 등급 | 5단계 (1~5). 재료 등급 기반 + 확률 보너스 |
| 요리 쓰임새 | 먹으면 버프, NPC 판매, 자유시장, 퀘스트 납품 (판매·시장·퀘스트는 다른 플러그인) |
| 사용 권한 | 섬장·부섬장·섬원·알바, 섬장이 계급별 설정 → `IslandHook` 이 판단 |
| 섬 경험치 | 완성된 요리를 꺼낼 때 → `CookCollectEvent` 발생, 지급은 섬 플러그인 |
| 호퍼 | 허용 (재료 자동 투입, 결과 자동 회수) |
| 숙련도·스킬 | 이번에는 만들지 않음. `MasteryHook` 과 이벤트로 연결 지점만 |

## 모듈 분담 (서로 상대 패키지를 수정하지 않는다)
- `pia.cooking` (리드): `CookingPlugin`, `CookCommand`, `config.yml`, `plugin.yml`
- 공용 계약 (리드, 변경 시 합의): `kitchen/*`, `item/ItemIdentity`, `hook/*`, `api/*`
- `pia.cooking.station` (Sol): 조리 도구 블록, GUI, 조리 진행, 호퍼, 저장, `stations.yml`
- `pia.cooking.content` (Sonnet): 레시피, 등급, 실패작, 요리 아이템·버프, 레시피북, `recipes.yml`, `items.yml`

## 데이터 흐름
```
[플레이어/호퍼] → station: 재료 보관
station → Kitchen.plan(stationId, 재료)       버튼에 "무엇이 나올지" 표시
station → CookStartEvent (취소 가능)
station → Kitchen.cook(...) → CookOutcome     결과·등급·조리시간 확정, 재료 소모
station: 시작 시각 저장, 시간이 지나면 결과 칸으로
[플레이어/호퍼]가 결과를 꺼냄 → station → CookCollectEvent
```

## 등급 공식 (content)
- 기본 등급 = 재료 등급의 가중 평균(주재료 가중치 config, 기본 2.0), 내림
- roll < 대성공 확률(기본 1%) → +2, roll < 상승 확률(기본 10%) + 섬 보너스 + 숙련도 보너스 → +1
- 상한 = 재료 중 최고 등급 + 1, 최대 5
- 실패작은 등급 1 고정

## 아이템 형식 (임시, 팀 합의 전)
PDC `pia:item_id`(STRING), `pia:grade`(INTEGER). 읽고 쓰기는 반드시 `ItemIdentity` 로만.
PDC 가 없는 바닐라 아이템은 `minecraft:<key>` 로 취급, 등급 1.

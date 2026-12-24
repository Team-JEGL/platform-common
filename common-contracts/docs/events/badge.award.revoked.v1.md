# badge.award.revoked.v1

지급된 배지 한 건이 회수되었음을 알리는 이벤트 계약입니다. `common-contracts` 1.7.0부터 JAR의
`schemas/events/badge.award.revoked.v1.schema.json`에 들어 있습니다
([소스](../../src/main/resources/schemas/events/badge.award.revoked.v1.schema.json)). `$id`는
`urn:team-jegl:contracts:badge-service:event:badge.award.revoked.v1`이고, 봉투 `dataschema`도 같은 값입니다.
스키마는 생산자 계약 검증용(엄격)이며, 소비자는 아래 규칙처럼 더 관대하게 읽습니다.
검증할 때는 CloudEvent 봉투 1.6.0 스키마를 그 `$id`로 함께 등록합니다. 이 문서는 JAR에 포함되지 않습니다.

회수 정책은 근거 ID가 필수인 관리자 회수입니다(D-V41-59). 이력은 보존하고, 회수된 지급은 본인 컬렉션에
"회수됨"으로 표시하며, 대표 배지로 장착되어 있으면 자동으로 해제하고 Default 테마로 바꿉니다(D-V41-36).
칭호 회수 [`title.award.revoked.v1`](title.award.revoked.v1.md)과 같은 모양이며, 다른 점은 아래에 표시했습니다.

## 봉투

| 필드 | 값 |
| --- | --- |
| 봉투 스키마 | CloudEvent 봉투 1.6.0 (`badge.*` 타입과 `/badge-service` 소스는 1.0.0부터 허용) |
| `source` | `/badge-service` (발행은 reward-service. `badge.award.granted.v1`과 같은 source 유지, D-V3-10) |
| `type` | `badge.award.revoked.v1` |
| `subject` | `award/<data.awardId>` (granted와 같은 집계) |
| `partitionkey`, Kafka key | `data.awardId` |
| `time` | `data.revokedAt` |
| `id` | 회수 1건당 하나. 재발행해도 바뀌지 않음 |

## data

| 필드 | 설명 |
| --- | --- |
| `awardId` | 회수한 지급 건. `badge.award.granted.v1`의 `data.awardId`와 연결하는 키 |
| `badgeId`, `userId` | 회수 대상 배지 정의와 사용자. 지급 건의 값과 같아야 함 |
| `version` | `2`. 종료 상태. `badge.award.granted.v1`에는 `data.version`이 없으므로 granted를 `1`로 봄 |
| `revocationId` | 생산자의 회수 멱등 키. 같은 회수 요청의 재시도는 같은 값 |
| `reasonCode` | `OPERATOR_REVOKED`(운영 회수), `POLICY_VIOLATION`(정책 위반), `DEFINITION_DEACTIVATED`(배지 정의 비활성화) |
| `revokedAt` | 회수 발생 시각(UTC, `Z`) |

자유 텍스트 사유와 회수 근거 ID(제재·판결 등)는 싣지 않습니다. 근거 ID는 생산 서비스가 회수 요청에서 필수로
받아 내부 감사 기록에 둡니다. 배지 식별 코드, 공개 여부, 희귀도 같은 정의 속성도 싣지 않습니다. 소비자는
이 이벤트만으로 배지 정의의 성격을 알 수 없고, 필요하면 `badgeId`로 소유 서비스에 묻습니다.

## 토픽

토픽은 `badge.award.granted.v1`과 같은 `badge.award.events`이고, Kafka key는 `data.awardId`입니다.
같은 key라 지급과 회수가 같은 파티션에 들어가 순서가 유지되며, 토픽·DLT·ACL을 따로 만들지 않습니다.
이 계약에 등록한 회수 소비자는 user-service입니다. 같은 토픽을 구독하는 notification-service는 회수 알림이
정해지기 전까지 `badge.award.revoked.v1`을 처리하지 않고 커밋합니다(모르는 `type` 무시 규칙).

**배포 순서**: user-service의 회수 소비자(DL-U03)를 reward-service의 회수 발행(DL-R02)보다 먼저 배포합니다.
지금 user-service는 `badge.award.events`에서 지급(`badge.award.granted.v1`) 이외의 타입을 무시하고 오프셋을
커밋합니다. 그래서 순서가 바뀌면 그 사이에 발행된 회수 이벤트가 유실됩니다.

## 소비자 규칙

소비자는 `awardId`별 상태를 버전으로 비교합니다. granted는 버전 `1`, revoked는 `2`입니다. 순서는 생산자
Outbox 재시도, DLT 재처리, 재배포 중 재소비 때문에 같은 토픽이어도 바뀔 수 있습니다.

1. **중복**: 봉투 `id`가 Inbox에 있으면 무시합니다. 같은 회수가 다른 `id`로 다시 와도 5번 버전 비교에서
   걸러지므로, Inbox와 버전 비교만으로 중복 반영이 막힙니다. `revocationId` 기준 중복 제거는 선택 사항입니다.
2. **지급 뒤 회수**: 소유 행을 종료 상태로 바꿉니다. 대표 배지로 장착되어 있으면 해제하고 Default 테마로
   바꿉니다. 지급 이력은 지우지 않습니다.
3. **회수가 먼저 도착(순서 역전)**: 지급 행이 없으면 tombstone(`award_kind=BADGE`, `award_id`,
   상태, `event_version=2`, `occurred_at=revokedAt`)을 기록하고 정상 처리(ack)합니다. 재시도하거나 DLT로
   보내지 않습니다.
4. **tombstone 뒤 지급 도착**: 지급 행을 tombstone 상태로 저장하고 ACTIVE로 만들지 않습니다. 활성화에
   따른 후속 처리(알림, 대표 배지 자동 장착 등)를 하지 않습니다.
5. **버전**: 저장된 버전보다 큰 이벤트만 반영합니다. 버전 필드가 없는 granted(`1`)는 회수(`2`)를 덮어쓰지
   않습니다.
6. **불일치**: 같은 `awardId`인데 `userId`나 `badgeId`가 지급 건과 다르면 계약 위반으로 보고 반영하지 않으며
   DLT로 보냅니다. 이 검사는 지급 행이 먼저 있을 때만 할 수 있습니다. 회수가 먼저 도착해 tombstone만 있으면
   나중에 온 지급과 비교할 값이 없어 불일치를 잡지 못하고 DLT로도 보내지 않습니다. 이 경우 지급은 4번대로
   tombstone 상태로 저장됩니다.
7. **모르는 사유 코드**: `reasonCode`가 목록에 없어도 거부하지 않고 회수로 처리합니다. 사유 코드 추가는
   v1 안에서 하위 호환 변경으로 다룹니다.
8. **tombstone 보존**: 토픽 보존 기간과 DLT 재처리 기간보다 길게 보존합니다. 정리 정책이 정해지기 전에는
   삭제하지 않습니다.
9. **완료된 목표 유지**: 회수는 해당 지급 건만 종료합니다. 지급의 원인이 된 챌린지 완료나 획득 목표 달성 기록은
   되돌리지 않습니다(D-V41-59).

사유 코드와 tombstone/소유 상태는 다음과 같이 대응시키는 것을 권장합니다.

| `reasonCode` | tombstone/소유 상태 |
| --- | --- |
| `OPERATOR_REVOKED`, `POLICY_VIOLATION` | `REVOKED` |
| `DEFINITION_DEACTIVATED` | `INACTIVE` |
| 모르는 값 | `REVOKED` |

## 생산자 규칙

- 회수 1건마다 이벤트 1건을 Outbox에 같은 트랜잭션으로 기록합니다. 배지 정의를 비활성화하면 활성 지급 건마다
  이벤트를 1건씩 발행합니다.
- 회수 요청에는 근거 ID가 필수입니다. 근거 ID가 없는 요청은 이벤트를 만들지 않고 거부합니다.
- 회수된 배지를 다시 지급할 때는 새 `awardId`로 `badge.award.granted.v1`을 발행합니다. 회수된 `awardId`는
  다시 쓰지 않습니다.
- 이미 회수된 지급 건을 다시 회수하면 새 이벤트를 만들지 않고 기존 결과를 돌려줍니다.
- 정의 비활성화처럼 다른 이벤트가 회수를 유발했다면 봉투 `causationid`에 그 이벤트 id를 넣습니다.

# platform-common

Team-JEGL 서비스에서 공유하는 Kotlin/JVM 기술 라이브러리입니다. Java 25와 Spring Boot 4를 기준으로 합니다.

| 모듈 | 역할 |
| --- | --- |
| `common-bom` | 플랫폼 모듈의 버전을 맞추고 Spring Boot BOM을 가져옵니다. |
| `common-contracts` | JSON Schema 2020-12 공통 계약을 리소스 JAR로 제공합니다. |
| `common-core` | [RFC 9562 UUID v7](https://www.rfc-editor.org/rfc/rfc9562.html#section-5.7) 생성기를 제공합니다. |
| `common-kafka` | CloudEvents 1.0 JSON 봉투와 Spring Kafka 재시도 및 DLT 설정을 제공합니다. |
| `common-test` | 테스트용 JUnit Jupiter 6, AssertJ, MockK와 JUnit Platform Launcher를 제공합니다. |
| `common-web` | Spring MVC의 Problem Details 오류 응답, 공통 코드, 요청 추적 ID를 제공합니다. |

## 빌드 및 검사

Java 25 환경에서 `./gradlew build`를 실행합니다. Windows에서는 `.\gradlew.bat build`를 사용합니다.
`build`에는 단위 테스트, ktlint, detekt 기본 규칙 검사, `common-core`의 Kover 80% 검사가 포함됩니다.
detekt는 독립 CLI로 실행하며 분석 범위는 Kotlin 소스의 구문과 기본 규칙입니다.
GitHub Actions는 Wrapper JAR 검증, Maven 메타데이터 생성, Git 이력 Secret 검사도 실행합니다.

## 소비 방법

현재 배포 전에는 이 저장소에서 `./gradlew publishToMavenLocal`을 실행한 후 소비 프로젝트의 저장소에
`mavenLocal()`과 `mavenCentral()`을 설정합니다. GitHub Packages에 배포한 버전을 소비할 때는 Maven 저장소
`https://maven.pkg.github.com/Team-JEGL/platform-common`을 등록하고 읽기 권한이 있는 자격 증명을 환경 변수나 CI
Secret으로 전달합니다.

```kotlin
val platformCommonVersion = "0.1.0-SNAPSHOT"

dependencies {
    implementation(platform("com.github.teamjegl:common-bom:$platformCommonVersion"))
    implementation("com.github.teamjegl:common-core")
    testImplementation("com.github.teamjegl:common-test")
}

tasks.test {
    useJUnitPlatform()
}
```

```kotlin
import com.github.teamjegl.common.core.UuidV7Generator

val idGenerator = UuidV7Generator()
val id = idGenerator.next()
```

UUID에 UTC 기준 Unix 밀리초가 들어갑니다. 같은 밀리초에 생성한 ID는 무작위 순서이며, 시계가 역행하면 ID의
타임스탬프도 역행할 수 있습니다.

## 공통 계약 스키마

`com.github.teamjegl:common-contracts:1.7.0` JAR에는 아래 JSON Schema 2020-12 파일이
`schemas/`에 들어 있습니다. 각 파일의 `$id`는
`urn:team-jegl:contracts:platform-common:schema:<이름>:<스키마 버전>` 형식입니다.

| 계약 | 스키마 버전 | JAR 리소스 |
| --- | --- | --- |
| CloudEvent 봉투 | 1.0.0 | `schemas/cloudevent-envelope.schema.json` |
| CloudEvent 봉투 | 1.1.0 | `schemas/cloudevent-envelope-1.1.0.schema.json` |
| CloudEvent 봉투 | 1.2.0 | `schemas/cloudevent-envelope-1.2.0.schema.json` |
| CloudEvent 봉투 | 1.3.0 | `schemas/cloudevent-envelope-1.3.0.schema.json` |
| CloudEvent 봉투 | 1.4.0 | `schemas/cloudevent-envelope-1.4.0.schema.json` |
| CloudEvent 봉투 | 1.5.0 | `schemas/cloudevent-envelope-1.5.0.schema.json` |
| CloudEvent 봉투 | 1.6.0 | `schemas/cloudevent-envelope-1.6.0.schema.json` |
| Problem Details | 1.0.0 | `schemas/problem-details.schema.json` |
| PrincipalRef | 1.0.0 | `schemas/principal-ref.schema.json` |
| ParticipationScope | 1.0.0 | `schemas/participation-scope.schema.json` |
| ResourceRef | 1.0.0 | `schemas/resource-ref.schema.json` |
| ResourcePublication | 1.0.0 | `schemas/resource-publication-1.0.0.schema.json` |

이벤트별 `data` 계약은 `schemas/events/`에 있습니다. `$id`는
`urn:team-jegl:contracts:<생산 서비스>:event:<이벤트 타입>` 형식이며 봉투의 `dataschema`와 같습니다.

| 이벤트 | 추가 버전 | JAR 리소스 | 문서 |
| --- | --- | --- | --- |
| `title.award.revoked.v1` | 1.6.0 | `schemas/events/title.award.revoked.v1.schema.json` | `common-contracts/docs/events/title.award.revoked.v1.md` |
| `badge.award.revoked.v1` | 1.7.0 | `schemas/events/badge.award.revoked.v1.schema.json` | `common-contracts/docs/events/badge.award.revoked.v1.md` |

`./gradlew :common-contracts:jar`를 실행하면
`common-contracts/build/libs/common-contracts-1.7.0.jar`가 생성됩니다. 언어와 빌드 도구에 관계없이 JAR에서
`schemas/`를 추출하거나 `common-contracts/src/main/resources/schemas/`의 파일을 직접 사용하세요.
검증기에 필요한 파일을 `$id`로 등록한 뒤 `$ref`로 참조하고, UUID와 날짜 검증을 위해 format assertion을 활성화하세요.
JVM에서 Maven 좌표로 가져오려면 `./gradlew :common-contracts:publishToMavenLocal`을 실행하고
`mavenLocal()`을 등록한 뒤, 소비 프로젝트의 계약 검증 설정에 위 좌표를 추가하세요. JAR에는 스키마만 포함되며
실행 시 의존성이 없습니다.
모듈 릴리스 태그는 `<module>/v<version>` 규칙을 따르며 소비 프로젝트는 `publishToMavenLocal`로 가져옵니다.

CloudEvent 스키마는 생산자 봉투를 검증합니다. 1.1.0은 auth, user, social, content, challenge,
reward, badge, notification의 `source`와 `type`을 허용합니다. 1.2.0은 여기에 community를 추가합니다.
1.3.0은 1.2.0의 허용 범위에 `/asset-service`와 `asset.<aggregate>.<event>.v<N>`을 추가합니다.
1.4.0은 1.3.0의 허용 범위에 `/activity-service`와 `activity.<aggregate>.<event>.v<N>`을 추가합니다.
1.5.0은 1.4.0의 허용 범위에 `title.<aggregate>.<event>.v<N>` 타입을 추가합니다(`/reward-service`에서 발행하며 `/title-service`는 허용하지 않습니다).
1.6.0은 1.5.0의 허용 범위에 `/ai-agent-service`와 `ai.<aggregate>.<event>.v<N>`을 추가합니다(`/ai-gateway-service`처럼
ai-agent-service 내부 모듈 이름은 허용하지 않습니다). 아직 저장소가 없는 신규 도메인의 `source`와 `type`은 저장소 이름과
생성 승인이 정해진 뒤 다음 봉투 버전에서 추가합니다.
`schemas/events/`에 없는 이벤트의 `data` 스키마와, Kafka Topic 및 키와 봉투 필드 사이의
일치 여부는 생산 서비스에서 검증합니다. ResourceRef의 namespace와 type은 이름 패턴에 맞으면 추가할 수 있으며
참조 대상의 존재 여부와 접근 권한은 소유 서비스에서 확인합니다.

ResourcePublication 검증에는 PrincipalRef와 ResourceRef 1.0.0을 각각의 `$id`로 등록합니다.
기존 user Q-04 enum은 D-V41-09에 따라 다음과 같이 매핑합니다.

| Q-04 값 | 공통 `visibility` | `audienceScopeRef.kind` | `homeSpaceRef` |
| --- | --- | --- | --- |
| `PUBLIC` | `PUBLIC` | `GLOBAL` | `null` |
| `FOLLOWERS` | `RESTRICTED` | `FOLLOWERS` | `null` |
| `PRIVATE` | `PRIVATE` | `SELF` | 생략 |

매핑 뒤에도 비로그인 비노출과 검색 끄기를 적용합니다. 실제 공개 범위는 소유 서비스가
원본 공간의 공개 상한, 대상 범위, 접근 권한의 교집합으로 판정합니다.

봉투와 Problem Details는 ai-team의 `contracts/common-platform/v0.1.0-draft/` 정제본에서 가져왔습니다.
참조 스키마 3종은 ai-team PR #8의 `EVENT_CONTRACT_PLAN.md` 4.3절을 따릅니다.
`./gradlew :common-contracts:test`로 계약 예시를 검증할 수 있습니다.

### common-contracts 1.7.0 변경 사항

- CloudEvent 봉투 1.6.0을 추가했습니다. ai-agent-service의 `ai.agent.*` 이벤트(`ai.agent.events`)를 이 봉투로
  검증할 수 있습니다.
- 배지 회수 이벤트 `badge.award.revoked.v1`의 `data` 계약을 `schemas/events/`에 추가했습니다(D-V41-59).
  토픽은 `badge.award.events`, Kafka key는 `awardId`이며 봉투 `source`는 지급 이벤트와 같은 `/badge-service`입니다.
- 기존 스키마와 `$id`는 바뀌지 않았으므로 1.6.0 소비자는 그대로 올릴 수 있습니다.

### common-contracts 1.6.0 변경 사항

칭호 회수 이벤트 `title.award.revoked.v1`의 `data` 계약을 `schemas/events/`에 추가했습니다. 토픽은
`title.award.events`, Kafka key는 `awardId`이며 CloudEvent 봉투 1.5.0을 사용합니다. 기존 스키마와 `$id`는
바뀌지 않았으므로 1.5.0 소비자는 그대로 올릴 수 있습니다.

## 웹 오류 응답

`common-web`을 의존성에 추가하면 Spring MVC 예외와 서블릿 오류 디스패치에
`application/problem+json`이 적용됩니다. `traceId`는 유효한 MDC 값 또는 수신
`traceparent`를 사용하며 둘 다 없으면 새로 생성합니다. 요청 처리 중에는 같은 MDC 키를 사용합니다.
서비스의 예외 처리기에서도 `ProblemDetails.create`로 공통 또는 서비스별 코드를 사용할 수
있습니다. 서비스 빈으로 `ProblemDetails`, `ProblemTraceFilter`, `ProblemDetailsAdvice`,
`ErrorController`를 재정의할 수 있습니다. 보안 필터가 직접 작성하는 응답과 OAuth/OIDC
프로토콜 응답은 해당 서비스의 보안 구성에서 처리합니다.

## Kafka 이벤트와 DLT

`common-kafka`의 `CloudEventCodec`으로 `CloudEvent`를 인코딩하거나 디코딩할 수 있습니다.
`toRecord(topic, event)`는 집계 ID를 Kafka 키로 사용하고 structured JSON 바이트와
`content-type` 헤더를 설정합니다. 생산에는 `StringSerializer`와 `ByteArraySerializer`를,
소비에는 각각 대응하는 역직렬화기를 사용합니다. 이벤트별 `data` 계약 검증은 생산 서비스에서 수행합니다.

KafkaTemplate이 있으면 Spring Boot 기본 비트랜잭션 리스너 팩터리에 재시도와 DLT가 적용됩니다.
서비스에서 다음 속성으로 동작을 조정할 수 있습니다.

```yaml
platform:
  common:
    kafka:
      retry:
        enabled: true
        max-retries: 2
        interval-ms: 1000
        dlt-suffix: .dlt
```

활성화 기본값은 `true`이며 `enabled: false`로 끌 수 있습니다.
`max-retries`는 최초 호출 이후 추가 시도 횟수입니다. 코덱이 잘못된 이벤트를
`InvalidCloudEventException`으로 거부하면 재시도 없이 DLT로 전달합니다.
Kafka DLT는 원본 토픽과 같은 파티션 번호를 사용하므로 서비스에서 충분한 파티션과 쓰기 권한을 준비합니다.
DLT 발행 실패는 복구 실패로 처리됩니다. 서비스에서 `CloudEventCodec`이나
`CommonErrorHandler` 빈을 제공하면 해당 기본 빈을 대체합니다.

## 버전 규칙

기술 라이브러리와 BOM은 `gradle.properties`의 `platformVersion`을 공유합니다. `common-contracts`는 스키마 계약 버전으로 관리합니다. 릴리스에는 SemVer를 적용합니다. 호환되지 않는
공개 API 변경은 MAJOR, 호환되는 기능 추가는 MINOR, 호환되는 버그 수정은 PATCH를 올립니다.
개발 중인 버전은 `-SNAPSHOT`을 붙입니다. 소비 프로젝트는 사용할 BOM 버전 하나를 지정합니다.

새 스키마 버전을 추가할 때는 기존 파일과 `$id`를 보존하고, 버전이 명시된 파일명과 고유한 `$id`로 새 스키마를 추가합니다.
`common-contracts` 모듈 버전을 SemVer에 따라 올리고, JAR에 두 스키마 버전을 함께 포함합니다.

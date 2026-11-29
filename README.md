# platform-common

Team-JEGL 서비스에서 공유하는 Kotlin/JVM 기술 라이브러리입니다. Java 25와 Spring Boot 4를 기준으로 합니다.

| 모듈 | 역할 |
| --- | --- |
| `common-bom` | 플랫폼 모듈의 버전을 맞추고 Spring Boot BOM을 가져옵니다. |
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

모든 모듈은 `gradle.properties`의 `platformVersion`을 공유합니다. 릴리스에는 SemVer를 적용합니다. 호환되지 않는
공개 API 변경은 MAJOR, 호환되는 기능 추가는 MINOR, 호환되는 버그 수정은 PATCH를 올립니다.
개발 중인 버전은 `-SNAPSHOT`을 붙입니다. 소비 프로젝트는 사용할 BOM 버전 하나를 지정합니다.

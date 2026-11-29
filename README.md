# platform-common

Team-JEGL 서비스에서 공유하는 Kotlin/JVM 기술 라이브러리입니다. Java 25와 Spring Boot 4를 기준으로 합니다.

| 모듈 | 역할 |
| --- | --- |
| `common-bom` | 플랫폼 모듈의 버전을 맞추고 Spring Boot BOM을 가져옵니다. |
| `common-core` | [RFC 9562 UUID v7](https://www.rfc-editor.org/rfc/rfc9562.html#section-5.7) 생성기를 제공합니다. |
| `common-test` | 테스트용 JUnit Jupiter 6, AssertJ, MockK와 JUnit Platform Launcher를 제공합니다. |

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

## 버전 규칙

모든 모듈은 `gradle.properties`의 `platformVersion`을 공유합니다. 릴리스에는 SemVer를 적용합니다. 호환되지 않는
공개 API 변경은 MAJOR, 호환되는 기능 추가는 MINOR, 호환되는 버그 수정은 PATCH를 올립니다.
개발 중인 버전은 `-SNAPSHOT`을 붙입니다. 소비 프로젝트는 사용할 BOM 버전 하나를 지정합니다.

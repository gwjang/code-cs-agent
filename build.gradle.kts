import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

group = "com.spoqa.csagent"
version = "1.0.0"

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val apiKey: String = localProperties.getProperty("API_KEY", "")
val githubToken: String = localProperties.getProperty("GITHUB_TOKEN", "")
val redisUrl: String = localProperties.getProperty("REDIS_URL", "redis://localhost:6379/0")

dependencies {
    // Koog 프레임워크 (AI 에이전트)
    implementation(libs.koog.agents)
    implementation(libs.koog.tools)

    // Koog - Google Gemini LLM 클라이언트
    implementation(libs.koog.google)

    // Ktor (GitHub API HTTP 클라이언트)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    // Redis (Kreds — 코루틴 네이티브)
    implementation(libs.kreds)

    // kotlinx
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)

    // 로깅
    implementation(libs.kotlin.logging)
    implementation(libs.logback.classic)

    // 테스트
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.spoqa.csagent.MainKt")
}

tasks.test {
    useJUnitPlatform()
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

tasks.withType<JavaExec>().configureEach {
    systemProperty("API_KEY", apiKey)
    systemProperty("GITHUB_TOKEN", githubToken)
    systemProperty("REDIS_URL", redisUrl)
    jvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

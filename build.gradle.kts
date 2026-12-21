plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    application
}

repositories {
    mavenCentral()
    maven("https://packages.confluent.io/maven/")
}

val ktorVersjon = "3.6.3"

dependencies {
    implementation("io.github.oshai:kotlin-logging-jvm:8.0.7")
    implementation("io.opentelemetry:opentelemetry-extension-kotlin:1.69.0")
    implementation("org.apache.kafka:kafka-clients:8.4.0-ccs")
    implementation("org.apache.avro:avro:1.12.2")
    implementation("io.confluent:kafka-avro-serializer:8.4.0")
    implementation("io.ktor:ktor-server-core:$ktorVersjon")
    implementation("io.ktor:ktor-server-netty:$ktorVersjon")
    implementation("io.ktor:ktor-client-core:$ktorVersjon")
    implementation("io.ktor:ktor-client-cio:$ktorVersjon")
    implementation("io.ktor:ktor-server-metrics-micrometer:$ktorVersjon")
    implementation("io.micrometer:micrometer-registry-prometheus:1.18.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    runtimeOnly("ch.qos.logback:logback-classic:1.6.10")
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:9.0")

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("io.mockk:mockk:1.14.13")
    testImplementation("io.ktor:ktor-client-mock:$ktorVersjon")
    testImplementation("io.kotest:kotest-assertions-core-jvm:6.2.7")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "no.nav.uføre.AppKt"
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "no.nav.uføre.AppKt"
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.map { cp ->
        cp.map { if (it.isDirectory) it else zipTree(it) }
    })
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    environment("NAIS_TOKEN_ENDPOINT", "http://localhost/token")
    environment("SAF_SCOPE", "api://localhost/.default")
    environment("KODEVERK_URL", "http://localhost")
    environment("KODEVERK_SCOPE", "api://localhost/.default")
    jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off")
}

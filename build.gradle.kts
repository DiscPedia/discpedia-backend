plugins {
	java
	id("org.springframework.boot") version "4.0.6"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.discpedia"
version = "0.0.1-SNAPSHOT"
description = "OAuth login community bootstrap"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.0.3")
	implementation("org.jsoup:jsoup:1.24.1")
	implementation("com.google.firebase:firebase-admin:9.12.0")
	implementation("org.thymeleaf.extras:thymeleaf-extras-springsecurity6")
	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	runtimeOnly("com.mysql:mysql-connector-j")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-client-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
	testImplementation("org.springframework.boot:spring-boot-starter-thymeleaf-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testRuntimeOnly("com.h2database:h2")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

val envAssignment = Regex("""(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)""")
val singleQuotedEnvValue = Regex("""'((?:\\'|[^'])*)'\s*(?:#.*)?""")
val doubleQuotedEnvValue = Regex(""""((?:\\.|[^"\\])*)"\s*(?:#.*)?""")
val envInlineComment = Regex("""\s+#""")
val envEscapes = mapOf('n' to "\n", 'r' to "\r", 't' to "\t", '"' to "\"", '\\' to "\\")
val envEscape = Regex("""\\([nrt"\\])""")

fun readLocalEnvironment(envFile: File): Map<String, String> = buildMap {
	if (!envFile.exists()) return@buildMap
	envFile.forEachLine(Charsets.UTF_8) { line ->
		val trimmed = line.trim()
		if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachLine

		val entry = envAssignment.matchEntire(trimmed)
			?: throw GradleException("Invalid project .env entry. Use KEY=value.")
		val (key, rawValue) = entry.destructured
		val value = rawValue.trimStart()
		val parsed = when {
			value.startsWith("'") -> singleQuotedEnvValue.matchEntire(value)?.groupValues?.get(1)?.replace("\\'", "'")
			value.startsWith("\"") -> doubleQuotedEnvValue.matchEntire(value)?.groupValues?.get(1)?.let { quoted ->
				envEscape.replace(quoted) { envEscapes.getValue(it.groupValues[1].single()) }
			}
			else -> rawValue.take(envInlineComment.find(rawValue)?.range?.first ?: rawValue.length).trim()
		} ?: throw GradleException("Invalid quoted value for $key in the project .env.")
		put(key, parsed)
	}
}

fun JavaExec.useLocalEnvironment(envFile: File) {
	doFirst {
		environment(readLocalEnvironment(envFile).filterKeys { it !in environment })
		val credentials = environment["FCM_CREDENTIALS_HOST_PATH"]?.toString()
		if (!environment.containsKey("GOOGLE_APPLICATION_CREDENTIALS") && !credentials.isNullOrBlank()) {
			val path = envFile.parentFile.resolve(credentials).toPath().normalize()
			environment("GOOGLE_APPLICATION_CREDENTIALS", path.toString())
		}
	}
}

val localEnvFile = layout.projectDirectory.file(".env").asFile

tasks.named<JavaExec>("bootRun") {
	useLocalEnvironment(localEnvFile)
}

tasks.register<JavaExec>("checkFcmConnection") {
	group = "verification"
	description = "Validate Firebase credentials with an FCM request in dry-run mode."
	classpath = sourceSets.test.get().runtimeClasspath
	mainClass = "com.discpedia.config.FcmConnectionCheck"
	useLocalEnvironment(localEnvFile)
}

tasks.register<JavaExec>("checkKopisConnection") {
	group = "verification"
	description = "Fetch a small KOPIS popular-music sample without starting the application."
	classpath = sourceSets.test.get().runtimeClasspath
	mainClass = "com.discpedia.config.KopisConnectionCheck"
	useLocalEnvironment(localEnvFile)
}

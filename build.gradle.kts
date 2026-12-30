plugins {
	java
	id("org.springframework.boot") version "4.1.4"
	id("io.spring.dependency-management") version "1.1.7"
	jacoco
}

group = "com.huong"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	// aws sqs
	implementation(platform("software.amazon.awssdk:bom:2.31.0"))
	implementation("software.amazon.awssdk:sqs")

	runtimeOnly("org.flywaydb:flyway-mysql")
	runtimeOnly("com.mysql:mysql-connector-j")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-mysql")
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
	useJUnitPlatform()
	exclude("**/*IT.class")
	finalizedBy("jacocoTestReport")
}

val integrationTest by tasks.registering(Test::class) {
	description = "Runs integration tests (*IT classes, needs Docker)"
	group = "verification"

	testClassesDirs = sourceSets.test.get().output.classesDirs
	classpath = sourceSets.test.get().runtimeClasspath

	useJUnitPlatform()
	include("**/*IT.class")
	shouldRunAfter(tasks.test)
}

tasks.named<JacocoReport>("jacocoTestReport"){
	dependsOn("test")
}

tasks.bootJar {
	archiveFileName.set("app.jar")
}

tasks.jar {
	enabled = false
}

dependencyLocking {
	lockAllConfigurations()
}
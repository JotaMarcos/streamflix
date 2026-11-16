// Serviço legado em Spring Boot 3.5: ponto de partida do laboratório de modernização.
plugins {
    java
    id("org.springframework.boot") version "3.5.16"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.openrewrite.rewrite") version "7.39.0"
}

group = "dev.streamflix"
version = "0.9.0"

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    rewrite(platform("org.openrewrite.recipe:rewrite-recipe-bom:3.37.0"))
    rewrite("org.openrewrite.recipe:rewrite-spring")
}

rewrite {
    // Receita oficial de migração para Spring Boot 4.0 (inclui as etapas 3.x intermediárias).
    activeRecipe("org.openrewrite.java.spring.boot4.UpgradeSpringBoot_4_0")
    isExportDatatables = true
}

tasks.test {
    useJUnitPlatform()
}

// Convenções da "estrada pavimentada": todo módulo herda a mesma toolchain,
// o mesmo BOM do Spring Boot e a mesma configuração de testes.
plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.protobuf) apply false
}

subprojects {
    apply(plugin = "java")
    group = "dev.streamflix"
    version = "1.0.0"

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    dependencies {
        val bom = rootProject.libs.spring.boot.bom
        "implementation"(platform(bom))
        "testImplementation"(platform(bom))
        "annotationProcessor"(platform(bom))
        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-parameters")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

}

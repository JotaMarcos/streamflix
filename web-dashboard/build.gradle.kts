plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    java
}

dependencies {
    implementation(project(":platform-starter"))
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
}

tasks.bootJar {
    enabled = false
}

tasks.jar {
    enabled = true
}

// O Angular compila para build/angular e entra no classpath como /static: o build não gera nada dentro de src/.
// Entradas e saídas declaradas deixam as tarefas up-to-date quando o frontend não mudou.
val npm = if (System.getProperty("os.name").lowercase().contains("win")) listOf("cmd", "/c", "npm") else listOf("npm")

val npmInstall = tasks.register<Exec>("npmInstall") {
    description = "Instala as dependências do frontend conforme o package-lock.json."
    inputs.files("package.json", "package-lock.json")
    outputs.file("node_modules/.package-lock.json")
    commandLine(npm + "install")
}

val ngBuild = tasks.register<Exec>("ngBuild") {
    description = "Compila o frontend Angular (configuração de produção) em build/angular."
    dependsOn(npmInstall)
    inputs.dir("src/main/angular")
    inputs.files("angular.json", "package.json", "package-lock.json", "tsconfig.json", "tsconfig.app.json")
    outputs.dir(layout.buildDirectory.dir("angular"))
    commandLine(npm + listOf("run", "build", "--", "--configuration", "production"))
}

tasks.processResources {
    from(ngBuild) {
        into("static")
    }
}

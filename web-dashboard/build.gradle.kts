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

// npm ci instala exatamente o que o package-lock.json fixa e falha se ele não bater com o package.json: a mesma
// árvore de dependências em toda máquina e no CI (OWASP A03:2025, cadeia de suprimentos).
val npmInstall = tasks.register<Exec>("npmInstall") {
    description = "Instala as dependências do frontend exatamente como o package-lock.json fixa."
    inputs.files("package.json", "package-lock.json")
    outputs.file("node_modules/.package-lock.json")
    commandLine(npm + "ci")
}

// Testes das regras do frontend (node --test); entram no check para rodar no ./gradlew build e no CI.
val npmTest = tasks.register<Exec>("npmTest") {
    description = "Roda os testes das regras do frontend com o runner nativo do Node."
    dependsOn(npmInstall)
    inputs.dir("src/main/angular/src/app")
    inputs.dir("src/test/js")
    inputs.files("package.json", "package-lock.json")
    val marker = layout.buildDirectory.file("npm-test/aprovado.txt")
    outputs.file(marker)
    commandLine(npm + listOf("test"))
    doLast { marker.get().asFile.writeText("npm test aprovado\n") }
}

tasks.check {
    dependsOn(npmTest)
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

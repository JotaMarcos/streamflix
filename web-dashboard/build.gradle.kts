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

tasks.register<Exec>("npmInstall") {
    workingDir = file(".")
    if (System.getProperty("os.name").lowercase().contains("win")) {
        commandLine("cmd", "/c", "npm", "install")
    } else {
        commandLine("npm", "install")
    }
}

tasks.register<Exec>("ngBuild") {
    dependsOn("npmInstall")
    workingDir = file(".")
    if (System.getProperty("os.name").lowercase().contains("win")) {
        commandLine("cmd", "/c", "npm", "run", "build", "--", "--configuration", "production")
    } else {
        commandLine("npm", "run", "build", "--", "--configuration", "production")
    }
}

tasks.register<Copy>("copyDist") {
    dependsOn("ngBuild")
    from("dist/web-dashboard/browser")
    into("src/main/resources/static")
}

tasks.named("processResources") {
    dependsOn("copyDist")
}

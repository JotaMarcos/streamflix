plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(project(":ratings-api"))
    implementation(project(":platform-starter"))
    implementation("org.springframework.boot:spring-boot-starter-grpc-server")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    testImplementation(libs.grpc.inprocess)
}

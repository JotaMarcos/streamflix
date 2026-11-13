plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(platform(libs.dgs.bom))
    implementation(project(":platform-starter"))
    implementation(project(":ratings-api"))
    implementation(libs.dgs.starter)
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-grpc-client")
    testImplementation(platform(libs.dgs.bom))
    testImplementation(libs.dgs.starter.test)
    testImplementation(libs.grpc.inprocess)
}

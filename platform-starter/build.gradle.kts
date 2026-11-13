// Starter corporativo: o equivalente didático ao "Spring Boot Netflix".
plugins {
    `java-library`
}

dependencies {
    api("org.springframework.boot:spring-boot-autoconfigure")
    api("io.micrometer:micrometer-core")
    compileOnly("org.springframework.boot:spring-boot-starter-webmvc")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
}

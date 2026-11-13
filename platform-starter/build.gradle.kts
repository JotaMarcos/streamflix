// Starter corporativo: o equivalente didático ao "Spring Boot Netflix".
plugins {
    `java-library`
}

dependencies {
    api("org.springframework.boot:spring-boot-autoconfigure")
    api("io.micrometer:micrometer-core")
    compileOnly("org.springframework.boot:spring-boot-starter-webmvc")
    compileOnly("org.springframework.graphql:spring-graphql")
    compileOnly("com.graphql-java:graphql-java")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
    testImplementation("org.springframework.graphql:spring-graphql")
    testImplementation("com.graphql-java:graphql-java")
}

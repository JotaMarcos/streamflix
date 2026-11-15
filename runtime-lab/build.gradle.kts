// Laboratórios de runtime: cada tarefa executa um experimento com flags de JVM explícitas.
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("--enable-preview") // StructuredTaskScope é preview no JDK 25
}

val launcher = javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) }

fun lab(name: String, mainClass: String, vararg jvm: String) = tasks.register<JavaExec>(name) {
    group = "streamflix-labs"
    javaLauncher.set(launcher)
    classpath = sourceSets["main"].runtimeClasspath
    this.mainClass.set(mainClass)
    jvmArgs("--enable-preview", "-Dstdout.encoding=UTF-8", *jvm)
}

lab("gcG1", "dev.streamflix.runtime.GcPauseLab", "-XX:+UseG1GC", "-Xms1g", "-Xmx1g")
lab("gcZgc", "dev.streamflix.runtime.GcPauseLab", "-XX:+UseZGC", "-Xms1g", "-Xmx1g")
lab("pinning", "dev.streamflix.runtime.PinningLab", "-Djdk.virtualThreadScheduler.parallelism=4")
lab("contextLoss", "dev.streamflix.runtime.ContextLossLab")

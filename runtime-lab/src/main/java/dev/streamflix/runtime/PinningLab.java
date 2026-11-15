package dev.streamflix.runtime;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;

/**
 * 200 tarefas em virtual threads, cada uma bloqueando 100 ms DENTRO de um bloco synchronized.
 * No JDK 21 o bloqueio prende (pinning) a thread portadora; no JDK 24+ (JEP 491) ela é liberada.
 * Execute em JDKs diferentes: java -Djdk.virtualThreadScheduler.parallelism=4 PinningLab.java
 */
public class PinningLab {

    static final int TASKS = 200;

    public static void main(String[] args) {
        Instant start = Instant.now();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < TASKS; i++) {
                Object lock = new Object(); // um lock por tarefa: não há disputa entre elas
                executor.submit(() -> {
                    synchronized (lock) {
                        sleep(100); // simula I/O bloqueante feito por biblioteca legada
                    }
                });
            }
        }
        long ms = Duration.between(start, Instant.now()).toMillis();
        System.out.printf("JDK %s | %d tarefas | tempo total: %d ms%n",
                Runtime.version().feature(), TASKS, ms);
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

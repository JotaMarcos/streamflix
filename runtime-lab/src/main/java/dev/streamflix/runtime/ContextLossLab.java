package dev.streamflix.runtime;

import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.ThreadFactory;

/**
 * O "bug silencioso" da concorrência estruturada: ThreadLocal não chega às subtarefas.
 * Frameworks guardam usuário autenticado, trace e transação em ThreadLocal.
 * Requer JDK 25 com --enable-preview (StructuredTaskScope, JEP 505).
 */
public class ContextLossLab {

    /** Simula o SecurityContextHolder: contexto implícito por thread. */
    static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<>();

    /** Alternativa moderna e finalizada no JDK 25 (JEP 506). */
    static final ScopedValue<String> SCOPED_USER = ScopedValue.newInstance();

    public static void main(String[] args) throws Exception {
        CURRENT_USER.set("ana@streamflix");

        System.out.println("1) fork padrão          -> " + forkReadingThreadLocal(Thread.ofVirtual().factory()));
        System.out.println("2) fábrica que propaga  -> " + forkReadingThreadLocal(propagating(Thread.ofVirtual().factory())));
        System.out.println("3) ScopedValue          -> " + ScopedValue.where(SCOPED_USER, "ana@streamflix")
                .call(ContextLossLab::forkReadingScopedValue));
    }

    static String forkReadingThreadLocal(ThreadFactory factory) throws InterruptedException {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.<String>awaitAllSuccessfulOrThrow(),
                cfg -> cfg.withThreadFactory(factory))) {
            var subtask = scope.fork(() -> String.valueOf(CURRENT_USER.get()));
            scope.join();
            return subtask.get();
        }
    }

    static String forkReadingScopedValue() throws InterruptedException {
        try (var scope = StructuredTaskScope.open()) {
            var subtask = scope.fork(() -> SCOPED_USER.orElse("null"));
            scope.join();
            return subtask.get();
        }
    }

    /**
     * Captura o valor na thread que chama fork() e o restaura na thread filha.
     * Em produção, use a biblioteca Micrometer Context Propagation, que faz isso para
     * todos os ThreadLocals registrados (segurança, tracing, MDC).
     */
    static ThreadFactory propagating(ThreadFactory delegate) {
        return task -> {
            String captured = CURRENT_USER.get();
            return delegate.newThread(() -> {
                CURRENT_USER.set(captured);
                try {
                    task.run();
                } finally {
                    CURRENT_USER.remove();
                }
            });
        };
    }
}

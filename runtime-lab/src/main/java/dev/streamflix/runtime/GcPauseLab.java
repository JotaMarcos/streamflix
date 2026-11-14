package dev.streamflix.runtime;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.management.NotificationEmitter;
import javax.management.openmbean.CompositeData;

import com.sun.management.GarbageCollectionNotificationInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Simula um serviço de streaming: um cache de longa duração (geração velha)
 * mais muito lixo de vida curta por requisição (geração jovem).
 * Mede a latência de cada "requisição": pausas de GC aparecem na cauda (p99,9 e máximo).
 */
public class GcPauseLab {

    private static final int CACHE_ENTRIES = 250_000;
    private static final int DURATION_SECONDS = Integer.getInteger("lab.seconds", 20);
    private static final int WORKERS = 2;

    /** Duração de cada pausa stop-the-world, em milissegundos. */
    private static final List<Long> PAUSES = new CopyOnWriteArrayList<>();

    public static void main(String[] args) throws Exception {
        listenToPauses();
        var cache = new ConcurrentHashMap<Integer, byte[]>();
        for (int i = 0; i < CACHE_ENTRIES; i++) {
            cache.put(i, new byte[1024]); // ~250 MB retidos: simula catálogo em memória
        }

        long deadline = System.nanoTime() + DURATION_SECONDS * 1_000_000_000L;
        List<long[]> perWorker = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        for (int w = 0; w < WORKERS; w++) {
            long[] samples = new long[5_000_000];
            perWorker.add(samples);
            threads.add(Thread.ofPlatform().start(() -> run(cache, deadline, samples)));
        }
        for (Thread t : threads) {
            t.join();
        }

        long[] all = perWorker.stream().flatMapToLong(Arrays::stream).filter(v -> v > 0).sorted().toArray();
        String gc = ManagementFactory.getGarbageCollectorMXBeans().stream()
                .map(GarbageCollectorMXBean::getName).reduce((a, b) -> a + " + " + b).orElse("?");
        System.out.printf("Coletor: %s%n", gc);
        System.out.printf("Requisições: %,d%n", all.length);
        long[] pauses = PAUSES.stream().mapToLong(Long::longValue).sorted().toArray();
        System.out.printf("Pausas STW: %d | soma: %d ms | maior: %d ms%n", pauses.length,
                Arrays.stream(pauses).sum(), pauses.length == 0 ? 0 : pauses[pauses.length - 1]);
        System.out.printf("Latência p50: %.3f ms | p99: %.3f ms | p99,9: %.3f ms | máximo: %.3f ms%n",
                pct(all, 50), pct(all, 99), pct(all, 99.9), all[all.length - 1] / 1e6);
    }

    private static void run(ConcurrentHashMap<Integer, byte[]> cache, long deadline, long[] samples) {
        var random = ThreadLocalRandom.current();
        int n = 0;
        while (System.nanoTime() < deadline && n < samples.length) {
            long start = System.nanoTime();
            // Lixo de vida curta: payload da resposta e objetos temporários.
            byte[] response = new byte[16 * 1024];
            response[random.nextInt(response.length)] = 1;
            // Renovação parcial do cache: alguns objetos sobrevivem e envelhecem.
            if (random.nextInt(100) == 0) {
                cache.put(random.nextInt(CACHE_ENTRIES), new byte[1024]);
            }
            byte[] hit = cache.get(random.nextInt(CACHE_ENTRIES));
            if (hit != null && hit.length + response.length < 0) {
                System.out.print(""); // impede eliminação do código pelo JIT
            }
            samples[n++] = System.nanoTime() - start;
        }
    }

    /**
     * Só contam pausas: no G1, os coletores "Young" e "Old"; no ZGC, os coletores "Pauses".
     * Os ciclos concorrentes ("Concurrent", "Cycles") rodam junto com a aplicação.
     */
    private static void listenToPauses() {
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            String name = bean.getName();
            boolean isPause = name.contains("Pauses") || name.endsWith("Young Generation")
                    || name.endsWith("Old Generation");
            if (!isPause) {
                continue;
            }
            ((NotificationEmitter) bean).addNotificationListener((notification, handback) -> {
                var info = GarbageCollectionNotificationInfo.from((CompositeData) notification.getUserData());
                PAUSES.add(info.getGcInfo().getDuration());
            }, n -> n.getType().equals(GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION), null);
        }
    }

    private static double pct(long[] sorted, double p) {
        int idx = (int) Math.min(sorted.length - 1, Math.ceil(p / 100.0 * sorted.length) - 1);
        return sorted[Math.max(0, idx)] / 1e6;
    }
}

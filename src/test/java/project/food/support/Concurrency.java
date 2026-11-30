package project.food.support;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

/**
 * 작업 N개를 동시에 출발시키고, 각 작업이 던진 예외를 모아 돌려준다.
 * 모든 스레드가 준비된 뒤 한 번에 출발해야 경합이 실제로 일어난다.
 */
public final class Concurrency {

    private Concurrency() {
    }

    public static List<Throwable> runConcurrently(int tasks, IntConsumer task) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(tasks, 32));
        CountDownLatch ready = new CountDownLatch(Math.min(tasks, 32));
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(tasks);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < tasks; i++) {
            final int index = i;
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    task.accept(index);
                } catch (Throwable e) {
                    errors.add(e);
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await(10, TimeUnit.SECONDS);
        start.countDown();
        if (!done.await(60, TimeUnit.SECONDS)) {
            throw new IllegalStateException("동시 작업이 60초 안에 끝나지 않음");
        }
        pool.shutdown();
        return errors;
    }
}

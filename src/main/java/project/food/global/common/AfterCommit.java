package project.food.global.common;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * DB 트랜잭션이 커밋된 뒤에만 실행할 작업(Redis 갱신 등)을 등록한다.
 *
 * Redis 는 DB 트랜잭션에 묶이지 않아, 트랜잭션 안에서 바로 바꾸면
 * 롤백돼도 Redis 값만 바뀐 채 남는다. 커밋 이후로 미뤄 DB 와 어긋나지 않게 한다.
 * 트랜잭션 밖에서 호출되면 즉시 실행한다.
 */
public final class AfterCommit {

    private AfterCommit() {
    }

    public static void run(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}

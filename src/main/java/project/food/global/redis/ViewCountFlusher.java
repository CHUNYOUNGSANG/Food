package project.food.global.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import project.food.domain.post.repository.PostRepository;

/**
 * Redis 에 쌓인 조회수 증가분을 주기적으로 DB(post.view_count)에 더한다.
 *
 * <ul>
 *   <li>증가분은 GETDEL 로 꺼내므로 서버가 여러 대여도 같은 증가분이 두 번 더해지지 않는다(분산 락 불필요).</li>
 *   <li>DB 반영에 실패하면 꺼낸 증가분을 Redis 에 되돌려 다음 주기에 다시 시도한다.</li>
 *   <li>게시글마다 짧은 트랜잭션 하나. 한 게시글의 실패가 다른 게시글 반영을 막지 않는다.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ViewCountFlusher {

    private final PostCountService postCountService;
    private final PostRepository postRepository;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${view-count.flush-interval-ms:60000}",
            initialDelayString = "${view-count.flush-interval-ms:60000}")
    public void scheduledFlush() {
        try {
            flush();
        } catch (RuntimeException e) {
            log.error("조회수 DB 반영 실패", e);
        }
    }

    /** @return 이번에 DB 에 더한 조회수 합계 */
    public long flush() {
        long flushed = 0;
        for (Long postId : postCountService.getDirtyPostIds()) {
            long delta = postCountService.takePendingViewCount(postId);
            if (delta <= 0) {
                continue;
            }
            try {
                transactionTemplate.executeWithoutResult(
                        status -> postRepository.addViewCount(postId, Math.toIntExact(delta)));
                flushed += delta;
            } catch (RuntimeException e) {
                postCountService.restorePendingViewCount(postId, delta);
                log.warn("조회수 반영 실패, 다음 주기에 재시도: postId={}, delta={}", postId, delta, e);
            }
        }
        if (flushed > 0) {
            log.info("조회수 DB 반영: {}건", flushed);
        }
        return flushed;
    }
}

package project.food.global.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

/**
 * 게시글 조회수 · 좋아요 수의 Redis 처리.
 *
 * <p><b>조회수</b>: DB 가 원본이고, Redis 는 아직 DB 에 반영하지 않은 증가분(delta)만 쌓는 버퍼다.
 * 조회마다 DB UPDATE 를 하지 않으려고 Redis 에 모았다가 {@link ViewCountFlusher} 가 주기적으로 DB 에 더한다.
 * Redis 데이터가 사라져도 잃는 것은 마지막 반영 이후의 증가분뿐이다.
 *
 * <p><b>좋아요 수</b>: post_like 행 수가 원본이고, Redis 는 그 개수의 캐시다.
 * 좋아요가 바뀌면 커밋 후 캐시를 지우고, 다음 조회 때 DB 에서 다시 센다(cache-aside).
 * 증감 카운터로 두면 동시 요청 · 롤백 때 DB 와 어긋난 값이 영구히 남기 때문이다.
 */
@Service
@RequiredArgsConstructor
public class PostCountService {

    private final StringRedisTemplate redisTemplate;

    static final String VIEW_DELTA_KEY = "view:delta:";
    static final String VIEW_DIRTY_SET = "view:dirty";
    static final String LIKE_KEY = "like:count:";

    /** 좋아요 수 캐시 유효 시간. 무효화와 조회가 엇갈려 생길 수 있는 오래된 값의 수명 상한 */
    private static final Duration LIKE_COUNT_TTL = Duration.ofMinutes(5);

    // ── 조회수 ──────────────────────────────────────────

    /** 조회 1회 기록. 아직 DB 에 반영되지 않은 증가분을 반환 */
    public long incrementViewCount(Long postId) {
        Long delta = redisTemplate.opsForValue().increment(VIEW_DELTA_KEY + postId);
        redisTemplate.opsForSet().add(VIEW_DIRTY_SET, String.valueOf(postId));
        return delta != null ? delta : 0L;
    }

    /** 아직 DB 에 반영되지 않은 조회수 증가분 */
    public long getPendingViewCount(Long postId) {
        String value = redisTemplate.opsForValue().get(VIEW_DELTA_KEY + postId);
        return value != null ? Long.parseLong(value) : 0L;
    }

    /** 증가분이 쌓인 게시글 ID 목록 */
    public Set<Long> getDirtyPostIds() {
        Set<String> members = redisTemplate.opsForSet().members(VIEW_DIRTY_SET);
        if (members == null) {
            return Set.of();
        }
        return members.stream().map(Long::valueOf).collect(Collectors.toSet());
    }

    /**
     * 증가분을 꺼내면서 지운다(GETDEL, 원자적).
     * 서버가 여러 대여도 같은 증가분을 두 서버가 함께 가져가지 않는다.
     * dirty 표시를 먼저 지워야, 꺼낸 직후 들어온 조회가 다시 표시를 남겨 다음 주기에 반영된다.
     */
    public long takePendingViewCount(Long postId) {
        redisTemplate.opsForSet().remove(VIEW_DIRTY_SET, String.valueOf(postId));
        String value = redisTemplate.opsForValue().getAndDelete(VIEW_DELTA_KEY + postId);
        return value != null ? Long.parseLong(value) : 0L;
    }

    /** DB 반영에 실패한 증가분을 되돌려 놓는다 (다음 주기에 다시 시도) */
    public void restorePendingViewCount(Long postId, long delta) {
        redisTemplate.opsForValue().increment(VIEW_DELTA_KEY + postId, delta);
        redisTemplate.opsForSet().add(VIEW_DIRTY_SET, String.valueOf(postId));
    }

    /** 게시글 삭제 시 증가분 제거 */
    public void deleteViewCount(Long postId) {
        redisTemplate.opsForSet().remove(VIEW_DIRTY_SET, String.valueOf(postId));
        redisTemplate.delete(VIEW_DELTA_KEY + postId);
    }

    // ── 좋아요 수 ────────────────────────────────────────

    /** 좋아요 수 조회. 캐시가 없으면 DB 에서 세서 채운다 */
    public long getLikeCount(Long postId, LongSupplier dbCounter) {
        String value = redisTemplate.opsForValue().get(LIKE_KEY + postId);
        if (value != null) {
            return Long.parseLong(value);
        }
        long count = dbCounter.getAsLong();
        redisTemplate.opsForValue().set(LIKE_KEY + postId, String.valueOf(count), LIKE_COUNT_TTL);
        return count;
    }

    /** 좋아요 수 캐시 무효화. 좋아요 추가 · 취소가 커밋된 뒤 호출한다 */
    public void evictLikeCount(Long postId) {
        redisTemplate.delete(LIKE_KEY + postId);
    }
}

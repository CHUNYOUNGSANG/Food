package project.food.global.redis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import project.food.domain.post.entity.Post;
import project.food.domain.post.service.PostService;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static project.food.support.Concurrency.runConcurrently;

@DisplayName("조회수: Redis 증가분 → DB 반영")
class ViewCountFlushTest extends IntegrationTestSupport {

    @Autowired
    private PostService postService;

    @Autowired
    private ViewCountFlusher flusher;

    @Autowired
    private LegacyViewCountMigrator legacyMigrator;

    @Autowired
    private TestFixtures fixtures;

    private int dbViewCount(Long postId) {
        return jdbcTemplate.queryForObject("SELECT view_count FROM post WHERE id = ?", Integer.class, postId);
    }

    @Test
    @DisplayName("조회 30회 후 반영하면 DB view_count 가 30")
    void flushWritesViewsToDb() {
        Post post = fixtures.post(fixtures.member());
        for (int i = 0; i < 30; i++) {
            postService.getPost(post.getId());
        }

        flusher.flush();

        assertThat(dbViewCount(post.getId())).isEqualTo(30);
    }

    @Test
    @DisplayName("반영 후 Redis 데이터가 모두 사라져도 조회수가 1부터 다시 시작하지 않는다")
    void viewCountSurvivesRedisDataLoss() {
        Post post = fixtures.post(fixtures.member());
        for (int i = 0; i < 30; i++) {
            postService.getPost(post.getId());
        }
        flusher.flush();

        redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Object>) c -> {
            c.serverCommands().flushAll();
            return null;
        });

        assertThat(postService.getPost(post.getId()).getViewCount()).isEqualTo(31);
    }

    @Test
    @DisplayName("조회 1,000회와 반영이 동시에 돌아도 증가분이 사라지거나 두 번 더해지지 않는다")
    void concurrentViewsAndFlushesLoseNothing() throws Exception {
        Post post = fixtures.post(fixtures.member());
        AtomicBoolean viewing = new AtomicBoolean(true);

        // 반영 작업 2개를 계속 돌려 서버 2대가 동시에 반영하는 상황을 만든다
        Thread flusherA = new Thread(() -> { while (viewing.get()) flusher.flush(); });
        Thread flusherB = new Thread(() -> { while (viewing.get()) flusher.flush(); });
        flusherA.start();
        flusherB.start();

        List<Throwable> errors = runConcurrently(1000, i -> postService.getPost(post.getId()));

        viewing.set(false);
        flusherA.join();
        flusherB.join();
        flusher.flush();

        assertThat(errors).isEmpty();
        assertThat(dbViewCount(post.getId())).isEqualTo(1000);
    }

    @Test
    @DisplayName("이전 방식 키(view:count:{id})의 누적 조회수를 옮겨 DB 에 반영한다")
    void migratesLegacyKeys() {
        Post post = fixtures.post(fixtures.member());
        redisTemplate.opsForValue().set("view:count:" + post.getId(), "57");

        legacyMigrator.migrate();
        legacyMigrator.migrate(); // 두 번 실행해도 한 번만 옮겨진다
        flusher.flush();

        assertThat(dbViewCount(post.getId())).isEqualTo(57);
        assertThat(redisTemplate.hasKey("view:count:" + post.getId())).isFalse();
    }
}

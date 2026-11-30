package project.food.global.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 이전 방식의 조회수 키(view:count:{postId})를 새 증가분 키로 한 번 옮긴다.
 *
 * 이전에는 조회수가 Redis 에만 누적되고 DB 는 갱신되지 않았으므로, 이전 키의 값 전체가
 * 아직 DB 에 반영되지 않은 증가분이다. GETDEL 로 꺼내므로 여러 번 실행되거나
 * 서버 여러 대가 동시에 실행해도 한 번만 옮겨진다. 이전 키가 없으면 아무것도 하지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyViewCountMigrator implements ApplicationRunner {

    private static final String LEGACY_PREFIX = "view:count:";

    private final StringRedisTemplate redisTemplate;
    private final PostCountService postCountService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            migrate();
        } catch (RuntimeException e) {
            // Redis 가 없어도 앱은 떠야 한다. 이전 키는 남아 있으니 다음 기동 때 다시 시도된다.
            log.warn("이전 조회수 키 이전 실패", e);
        }
    }

    public int migrate() {
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(LEGACY_PREFIX + "*").count(500).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            cursor.forEachRemaining(keys::add);
        }

        int moved = 0;
        for (String key : keys) {
            String value = redisTemplate.opsForValue().getAndDelete(key);
            if (value == null) {
                continue;
            }
            long views = Long.parseLong(value);
            if (views > 0) {
                postCountService.restorePendingViewCount(Long.valueOf(key.substring(LEGACY_PREFIX.length())), views);
                moved++;
            }
        }
        if (moved > 0) {
            log.info("이전 조회수 키 {}개를 증가분 키로 옮김 (다음 반영 주기에 DB 에 더해짐)", moved);
        }
        return moved;
    }
}

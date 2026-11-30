package project.food.global.jwt;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    private static final String KEY_PREFIX = "refresh:token:";

    public void save(Long memberId, String refreshToken) {
        redisTemplate.opsForValue().set(
                KEY_PREFIX + memberId,
                refreshToken,
                Duration.ofMillis(refreshTokenExpiration)
        );
    }

    /**
     * 저장된 토큰이 currentToken 일 때만 newToken 으로 바꾼다 (Lua 스크립트, 원자적).
     * 확인(GET)과 교체(SET)를 따로 하면, 같은 토큰으로 동시에 들어온 재발급 요청이
     * 둘 다 확인을 통과해 둘 다 새 토큰을 받는다. 한 스크립트로 묶어 한 요청만 성공시킨다.
     */
    private static final RedisScript<Long> ROTATE_SCRIPT = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3])
              return 1
            end
            return 0
            """, Long.class);

    /** @return 교체에 성공했으면 true. 이미 교체됐거나 로그아웃된 토큰이면 false */
    public boolean rotate(Long memberId, String currentToken, String newToken) {
        Long result = redisTemplate.execute(ROTATE_SCRIPT, List.of(KEY_PREFIX + memberId),
                currentToken, newToken, String.valueOf(refreshTokenExpiration));
        return result != null && result == 1L;
    }

    public void delete(Long memberId) {
        redisTemplate.delete(KEY_PREFIX + memberId);
    }
}
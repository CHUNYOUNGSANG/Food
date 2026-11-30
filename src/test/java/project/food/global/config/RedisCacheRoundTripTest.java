package project.food.global.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import project.food.domain.post.service.PostService;
import project.food.domain.restaurant.entity.Restaurant;
import project.food.domain.restaurant.repository.RestaurantRepository;
import project.food.domain.restaurant.service.RestaurantService;
import project.food.global.common.CachedPage;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 캐시는 "넣을 때(직렬화)"가 아니라 "꺼낼 때(역직렬화)" 깨진다. 그래서 같은 호출을 두 번 해서
 * 두 번째 호출이 Redis 에서 읽은 값으로 정상 응답하는지 확인한다.
 */
@DisplayName("Redis 캐시: 저장한 값을 다시 읽을 수 있다")
@TestPropertySource(properties = "spring.cache.type=redis")
class RedisCacheRoundTripTest extends IntegrationTestSupport {

    @Autowired private RestaurantService restaurantService;
    @Autowired private RestaurantRepository restaurantRepository;
    @Autowired private PostService postService;
    @Autowired private TestFixtures fixtures;

    @Test
    @DisplayName("맛집 목록: 두 번째 호출은 DB 가 바뀌어도 캐시 값을 그대로 돌려준다")
    void restaurantSearchIsReadBackFromRedis() {
        restaurantRepository.save(Restaurant.builder().sourceId("k-1").name("국밥집").address("서울")
                .category("한식").latitude(37.5).longitude(127.0).build());

        CachedPage<?> first = restaurantService.search(null, 0, 10);
        restaurantRepository.deleteAll(); // 캐시에서 읽는다면 지워도 결과가 같아야 한다
        CachedPage<?> second = restaurantService.search(null, 0, 10);

        assertThat(redisTemplate.keys("restaurants::*")).isNotEmpty();
        assertThat(second.getTotalElements()).isEqualTo(1);
        assertThat(second.getContent()).usingRecursiveComparison().isEqualTo(first.getContent());
    }

    @Test
    @DisplayName("추천 · 인기 맛집과 게시글 목록도 캐시에서 다시 읽힌다")
    void rankingAndPostListAreReadBackFromRedis() {
        fixtures.post(fixtures.member());

        restaurantService.getRecommended(null, 10);
        restaurantService.getPopular(null, 10);
        postService.getAllPosts(org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(restaurantService.getRecommended(null, 10)).isNotNull();
        assertThat(restaurantService.getPopular(null, 10)).isNotNull();
        assertThat(postService.getAllPosts(org.springframework.data.domain.PageRequest.of(0, 10))
                .getContent()).hasSize(1);
    }
}

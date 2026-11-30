package project.food.domain.post.service;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import project.food.domain.member.entity.Member;
import project.food.domain.post.entity.Post;
import project.food.domain.post.entity.PostImage;
import project.food.domain.post.repository.PostRepository;
import project.food.domain.restaurant.entity.Restaurant;
import project.food.domain.restaurant.repository.RestaurantRepository;
import project.food.domain.tag.entity.PostTag;
import project.food.domain.tag.entity.Tag;
import project.food.domain.tag.repository.TagRepository;
import project.food.global.common.CachedPage;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 게시글 목록 조회의 SQL 실행 수를 Hibernate Statistics 로 센다.
 * 게시글 20개 · 작성자 20명 · 맛집 20곳 · 게시글마다 이미지 2장 · 태그 2개.
 */
@DisplayName("게시글 목록 조회 SQL 수")
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class PostListQueryCountTest extends IntegrationTestSupport {

    private static final int POSTS = 20;

    @Autowired private PostService postService;
    @Autowired private PostRepository postRepository;
    @Autowired private RestaurantRepository restaurantRepository;
    @Autowired private TagRepository tagRepository;
    @Autowired private TestFixtures fixtures;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void setUp() {
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        List<Member> writers = fixtures.members(POSTS);
        transactionTemplate.executeWithoutResult(status -> {
            Tag spicy = tagRepository.save(Tag.builder().name("매운맛").build());
            Tag cheap = tagRepository.save(Tag.builder().name("가성비").build());
            for (int i = 0; i < POSTS; i++) {
                Restaurant restaurant = restaurantRepository.save(Restaurant.builder()
                        .sourceId("kakao-" + i).name("식당 " + i).address("서울").category("한식")
                        .latitude(37.5).longitude(127.0).build());
                Post post = Post.builder().member(writers.get(i)).restaurant(restaurant)
                        .title("리뷰 " + i).content("내용").rating(4.0).build();
                for (int order = 0; order < 2; order++) {
                    post.addImage(PostImage.builder().originalFileName("a.jpg").storedFileName("s.jpg")
                            .filePath("post/s.jpg").fileSize(100L).displayOrder(order).build());
                }
                post.addPostTag(PostTag.builder().post(post).tag(spicy).build());
                post.addPostTag(PostTag.builder().post(post).tag(cheap).build());
                postRepository.save(post);
            }
        });
    }

    @Test
    @DisplayName("게시글 20개 목록을 SQL 5개로 조회한다 (목록+작성자+맛집 JOIN · 개수 · 이미지 · 게시글태그 · 태그 IN 일괄)")
    void listQueryCount() {
        statistics.clear();

        CachedPage<?> page = postService.getAllPosts(PageRequest.of(0, POSTS));

        long statements = statistics.getPrepareStatementCount();
        System.out.println("MEASURE posts=" + page.getContent().size() + " statements=" + statements);
        assertThat(page.getContent()).hasSize(POSTS);
        assertThat(statements).isEqualTo(5);
    }
}

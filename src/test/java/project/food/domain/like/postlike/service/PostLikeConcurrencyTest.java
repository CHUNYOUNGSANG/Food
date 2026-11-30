package project.food.domain.like.postlike.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import project.food.domain.like.postlike.repository.PostLikeRepository;
import project.food.domain.member.entity.Member;
import project.food.domain.post.entity.Post;
import project.food.global.exception.CustomException;
import project.food.global.exception.ErrorCode;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static project.food.support.Concurrency.runConcurrently;

@DisplayName("게시글 좋아요 동시성 (MySQL · Redis)")
class PostLikeConcurrencyTest extends IntegrationTestSupport {

    @Autowired
    private PostLikeService postLikeService;

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private TestFixtures fixtures;

    /** 화면에 나가는 좋아요 수 (Redis 캐시 우선) */
    private long shownLikeCount(Long postId) {
        return postLikeService.getLikeCount(null, postId).getLikeCount();
    }

    @Test
    @DisplayName("같은 회원이 좋아요를 동시에 50번 눌러도 1건만 저장되고, 나머지는 409(ALREADY_LIKED)")
    void sameMemberConcurrentLikes() throws Exception {
        Member member = fixtures.member();
        Post post = fixtures.post(member);

        List<Throwable> errors = runConcurrently(50,
                i -> postLikeService.addLike(member.getId(), post.getId()));

        assertThat(postLikeRepository.countByPostId(post.getId())).isEqualTo(1);
        assertThat(errors).hasSize(49);
        assertThat(errors).allSatisfy(e -> {
            assertThat(e).isInstanceOf(CustomException.class);
            assertThat(((CustomException) e).getErrorCode()).isEqualTo(ErrorCode.ALREADY_LIKED);
        });
        assertThat(shownLikeCount(post.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("서로 다른 100명이 동시에 좋아요하면 DB 와 화면 좋아요 수 모두 100")
    void manyMembersConcurrentLikes() throws Exception {
        Post post = fixtures.post(fixtures.member());
        List<Member> members = fixtures.members(100);

        List<Throwable> errors = runConcurrently(100,
                i -> postLikeService.addLike(members.get(i).getId(), post.getId()));

        assertThat(errors).isEmpty();
        assertThat(postLikeRepository.countByPostId(post.getId())).isEqualTo(100);
        assertThat(shownLikeCount(post.getId())).isEqualTo(100);
    }

    @Test
    @DisplayName("좋아요 취소를 동시에 두 번 보내도 화면 좋아요 수가 DB 와 같다")
    void concurrentDoubleUnlikeKeepsCounterInSync() throws Exception {
        Post post = fixtures.post(fixtures.member());
        Member a = fixtures.member();
        Member b = fixtures.member();
        postLikeService.addLike(a.getId(), post.getId());
        postLikeService.addLike(b.getId(), post.getId());

        List<Throwable> errors = runConcurrently(2,
                i -> postLikeService.removeLike(a.getId(), post.getId()));

        long dbCount = postLikeRepository.countByPostId(post.getId());
        assertThat(dbCount).isEqualTo(1);
        assertThat(shownLikeCount(post.getId())).isEqualTo(dbCount);
        assertThat(errors).hasSize(1);
        assertThat(((CustomException) errors.get(0)).getErrorCode()).isEqualTo(ErrorCode.LIKE_NOT_FOUND);
    }
}

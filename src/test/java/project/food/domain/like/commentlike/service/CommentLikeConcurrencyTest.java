package project.food.domain.like.commentlike.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import project.food.domain.comment.entity.Comment;
import project.food.domain.member.entity.Member;
import project.food.global.exception.CustomException;
import project.food.global.exception.ErrorCode;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static project.food.support.Concurrency.runConcurrently;

@DisplayName("댓글 좋아요 동시성 (MySQL)")
class CommentLikeConcurrencyTest extends IntegrationTestSupport {

    @Autowired private CommentLikeService commentLikeService;
    @Autowired private TestFixtures fixtures;

    @Test
    @DisplayName("같은 회원이 댓글 좋아요를 동시에 50번 눌러도 1건, 나머지는 409(ALREADY_LIKED)")
    void sameMemberConcurrentCommentLikes() throws Exception {
        Member member = fixtures.member();
        Comment comment = fixtures.comment(fixtures.post(member), member);

        List<Throwable> errors = runConcurrently(50,
                i -> commentLikeService.addLike(member.getId(), comment.getId()));

        assertThat(commentLikeService.getLikeCount(null, comment.getId()).getLikeCount()).isEqualTo(1);
        assertThat(errors).hasSize(49).allSatisfy(e ->
                assertThat(((CustomException) e).getErrorCode()).isEqualTo(ErrorCode.ALREADY_LIKED));
    }

    @Test
    @DisplayName("댓글 좋아요 취소를 동시에 두 번 보내면 한 번만 성공하고 한 번은 404(LIKE_NOT_FOUND)")
    void concurrentDoubleUnlike() throws Exception {
        Member member = fixtures.member();
        Comment comment = fixtures.comment(fixtures.post(member), member);
        commentLikeService.addLike(member.getId(), comment.getId());

        List<Throwable> errors = runConcurrently(2,
                i -> commentLikeService.removeLike(member.getId(), comment.getId()));

        assertThat(errors).hasSize(1);
        assertThat(((CustomException) errors.get(0)).getErrorCode()).isEqualTo(ErrorCode.LIKE_NOT_FOUND);
        assertThat(commentLikeService.getLikeCount(null, comment.getId()).getLikeCount()).isZero();
    }
}

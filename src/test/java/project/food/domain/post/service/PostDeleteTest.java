package project.food.domain.post.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import project.food.domain.comment.entity.Comment;
import project.food.domain.like.commentlike.service.CommentLikeService;
import project.food.domain.like.postlike.service.PostLikeService;
import project.food.domain.member.entity.Member;
import project.food.domain.post.entity.Post;
import project.food.global.exception.CustomException;
import project.food.global.exception.ErrorCode;
import project.food.support.IntegrationTestSupport;
import project.food.support.TestFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("게시글 삭제")
class PostDeleteTest extends IntegrationTestSupport {

    @Autowired private PostService postService;
    @Autowired private PostLikeService postLikeService;
    @Autowired private CommentLikeService commentLikeService;
    @Autowired private TestFixtures fixtures;

    private long count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }

    @Test
    @DisplayName("댓글 좋아요 · 게시글 좋아요가 달린 게시글도 FK 오류 없이 지워지고, Redis 카운터도 정리된다")
    void deletePostWithLikesAndCommentLikes() {
        Member writer = fixtures.member();
        Member reader = fixtures.member();
        Post post = fixtures.post(writer);
        Comment comment = fixtures.comment(post, reader);
        postLikeService.addLike(reader.getId(), post.getId());
        commentLikeService.addLike(writer.getId(), comment.getId());
        postService.getPost(post.getId());                         // view 증가분 생성
        postLikeService.getLikeCount(null, post.getId());          // like 캐시 생성

        postService.deletePost(post.getId(), writer.getId());

        assertThat(count("post")).isZero();
        assertThat(count("comments")).isZero();
        assertThat(count("post_like")).isZero();
        assertThat(count("comment_like")).isZero();
        assertThat(redisTemplate.hasKey("view:delta:" + post.getId())).isFalse();
        assertThat(redisTemplate.hasKey("like:count:" + post.getId())).isFalse();
        assertThat(redisTemplate.opsForSet().isMember("view:dirty", String.valueOf(post.getId()))).isFalse();
    }

    @Test
    @DisplayName("작성자가 아니면 삭제할 수 없고 데이터는 그대로다")
    void onlyWriterCanDelete() {
        Member writer = fixtures.member();
        Member other = fixtures.member();
        Post post = fixtures.post(writer);

        assertThatThrownBy(() -> postService.deletePost(post.getId(), other.getId()))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.POST_ACCESS_DENIED);
        assertThat(count("post")).isEqualTo(1);
    }
}

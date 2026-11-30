package project.food.support;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import project.food.domain.comment.entity.Comment;
import project.food.domain.comment.repository.CommentRepository;
import project.food.domain.member.entity.Member;
import project.food.domain.member.repository.MemberRepository;
import project.food.domain.post.entity.Post;
import project.food.domain.post.repository.PostRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 통합 테스트용 데이터 준비. 각 메서드는 자기 트랜잭션에서 커밋한다
 * (동시성 테스트의 작업 스레드가 데이터를 볼 수 있어야 하므로).
 */
@Component
public class TestFixtures {

    private final MemberRepository memberRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;

    public TestFixtures(MemberRepository memberRepository, PostRepository postRepository,
                        CommentRepository commentRepository) {
        this.memberRepository = memberRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
    }

    @Transactional
    public Member member() {
        String key = UUID.randomUUID().toString().substring(0, 8);
        return memberRepository.save(Member.builder()
                .email(key + "@test.com")
                .password("encoded")
                .name("tester")
                .nickname("nick-" + key)
                .build());
    }

    @Transactional
    public List<Member> members(int count) {
        List<Member> members = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            members.add(member());
        }
        return members;
    }

    @Transactional
    public Post post(Member writer) {
        return postRepository.save(Post.builder()
                .member(writer)
                .title("맛집 리뷰")
                .content("맛있어요")
                .rating(4.5)
                .build());
    }

    @Transactional
    public Comment comment(Post post, Member writer) {
        return commentRepository.save(Comment.builder()
                .post(post)
                .member(writer)
                .content("동의합니다")
                .build());
    }
}

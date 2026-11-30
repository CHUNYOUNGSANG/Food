package project.food.domain.post.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import project.food.domain.post.entity.Post;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = {"member", "restaurant"})
    Page<Post> findByMemberId(Long memberId, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "restaurant"})
    Page<Post> findByTitleContaining(String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "restaurant"})
    Page<Post> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"member"})
    Page<Post> findByRestaurant_IdOrderByCreatedAtDesc(Long restaurantId, Pageable pageable);

    @EntityGraph(attributePaths = {"member"})
    Page<Post> findByRestaurantIsNull(Pageable pageable);

    @EntityGraph(attributePaths = {"member", "restaurant"})
    Optional<Post> findWithDetailsById(Long id);

    /**
     * 조회수 증가분을 DB 에 더한다. 읽고-더하고-쓰지 않고 한 문장으로 더해 동시 반영에도 값이 사라지지 않는다.
     * @return 갱신된 행 수 (게시글이 이미 삭제됐으면 0)
     */
    @org.springframework.data.jpa.repository.Modifying
    @Query("UPDATE Post p SET p.viewCount = p.viewCount + :delta WHERE p.id = :postId")
    int addViewCount(@Param("postId") Long postId, @Param("delta") int delta);

    @Query("SELECT p.id FROM Post p WHERE p.member.id = :memberId")
    List<Long> findIdsByMemberId(@Param("memberId") Long memberId);

}

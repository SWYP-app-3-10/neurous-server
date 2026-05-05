package com.example.server.domain.content.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;

@Repository
public interface ContentRepository extends JpaRepository<Content, Long> {

	@Query("""
		SELECT c FROM Content c
		WHERE c.contentLevel = :level
		  AND c.contentCategory = :category
		ORDER BY c.batchTime DESC, c.contentId DESC
	""")
	List<Content> findByCategoryAndLevel(
			@Param("level") ContentLevel level,
			@Param("category") ContentCategory category,
			Pageable pageable
	);

	@Query("""
		    SELECT c FROM Content c
		    WHERE c.contentLevel = :level
		      AND c.title LIKE %:keyword%
		    ORDER BY c.contentId DESC
		""")
	List<Content> searchByTitle(
			@Param("level") ContentLevel level,
			@Param("keyword") String keyword,
			Pageable pageable
	);

	boolean existsByNewsArticleIdAndContentLevel(Long newsArticleId, ContentLevel contentLevel);

	@Query("""
        SELECT c
        FROM Content c
        WHERE c.contentLevel = :level
          AND c.contentCategory = :category
          AND NOT EXISTS (
              SELECT 1
              FROM ReadContent rc
              WHERE rc.user.id = :userId
                AND rc.content.contentId = c.contentId
          )
        ORDER BY c.batchTime DESC, c.contentId DESC
    """)
	List<Content> findByCategoryAndLevelExcludeReadByUser(
			@Param("userId") Long userId,
			@Param("level") ContentLevel level,
			@Param("category") ContentCategory category,
			Pageable pageable
	);

	// ContentRepository.java
	@Modifying
	@Query("UPDATE Content c SET c.hits = c.hits + 1 WHERE c.contentId = :contentId")
	void incrementHits(@Param("contentId") Long contentId);

	// 다음 글 후보: 난이도·카테고리가 맞고, 안 읽었고, 제외 목록(홈 추천 글)에 없는 최신 글
	@Query("""
		SELECT c FROM Content c
		WHERE c.contentLevel = :level
		  AND c.contentCategory = :category
		  AND c.contentId NOT IN :excludeIds
		  AND NOT EXISTS (
		      SELECT 1
		      FROM ReadContent rc
		      WHERE rc.user.id = :userId
		        AND rc.content.contentId = c.contentId
		  )
		ORDER BY c.batchTime DESC, c.contentId DESC
	""")
	List<Content> findNextContentCandidates(
			@Param("userId") Long userId,
			@Param("level") ContentLevel level,
			@Param("category") ContentCategory category,
			@Param("excludeIds") List<Long> excludeIds,
			Pageable pageable
	);
}

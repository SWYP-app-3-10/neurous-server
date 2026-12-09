package com.example.server.domain.content.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.server.domain.content.entity.vo.ContentCategory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.server.domain.content.entity.ReadContent;

@Repository
public interface ReadContentRepository extends JpaRepository<ReadContent, Long> {

	boolean existsByUser_IdAndContent_ContentId(Long userId, Long contentId);

	Optional<ReadContent> findByUser_IdAndContent_ContentId(Long userId, Long contentId);

	//마이페이지용 사용자 데이터 조회 * 읽은 컨텐츠 + 퀴즈 정답 여부
	@Query("""
		select rc from ReadContent rc
		join fetch rc.content c
		left join fetch rc.quizSolve qs
		where rc.user.id = :userId
		  and rc.readAt between :startOfWeek and :endOfWeek
		order by rc.readAt desc
		""")
	List<ReadContent> findWeeklyHistory(
		@Param("userId") Long userId,
		@Param("startOfWeek") LocalDateTime startOfWeek, //시작주
		@Param("endOfWeek") LocalDateTime endOfWeek
	);

	Optional<ReadContent> findTopByUser_IdAndContent_ContentIdOrderByReadAtDesc(Long userId, Long contentId);

	// 완독 여부만 조회한다. 기록이 없으면 Optional.empty()
	@Query("select rc.isCompleted from ReadContent rc where rc.user.id = :userId and rc.content.contentId = :contentId")
	Optional<Boolean> findCompletedByUserIdAndContentId(@Param("userId") Long userId, @Param("contentId") Long contentId);

	// 현재 글을 제외하고 가장 최근에 다 읽은 글의 카테고리 (다음 글 카테고리 판단용)
	@Query("""
		select c.contentCategory from ReadContent rc
		join rc.content c
		where rc.user.id = :userId
		  and c.contentId <> :currentContentId
		  and rc.isCompleted = true
		order by rc.readAt desc, rc.readContentId desc
		""")
	List<ContentCategory> findRecentReadCategories(
			@Param("userId") Long userId,
			@Param("currentContentId") Long currentContentId,
			Pageable pageable
	);
}



package com.example.server.domain.content.entity;

import java.time.LocalDateTime;

import com.example.server.domain.quiz.entity.QuizSolve;
import com.example.server.domain.user.entity.User;
import com.example.server.global.domain.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "read_content")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)

public class ReadContent extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "read_content_id")
	private Long readContentId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "content_id", nullable = false)
	private Content content;

	@Column(name = "read_at", nullable = false)
	private LocalDateTime readAt; //언제 읽었는지

	@Column(name = "is_completed", nullable = false, columnDefinition = "TINYINT(1)")
	private boolean isCompleted = false;

	// 마이페이지 조회를 위한 양방향 연관관계
	@OneToOne(mappedBy = "readContent", fetch = FetchType.LAZY)
	private QuizSolve quizSolve;

	//해당 글에 대한 난이도 평가
	@OneToOne(mappedBy = "readContent", fetch = FetchType.LAZY)
	private ContentDifficultyEvaluation contentDifficultyEvaluation;

	private ReadContent(User user, Content content) {
		this.user = user;
		this.content = content;
		this.readAt = LocalDateTime.now();
	}

	public static ReadContent of(User user, Content content) {
		return new ReadContent(user, content);
	}

	public void setTime(LocalDateTime now) {
		this.readAt = now;
	}

	public void complete() {
		this.isCompleted = true;
	}

}

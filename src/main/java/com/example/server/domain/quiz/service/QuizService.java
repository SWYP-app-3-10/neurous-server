package com.example.server.domain.quiz.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.example.server.domain.attendance.service.AttendanceService;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.service.NextContentService;
import com.example.server.domain.mission.entity.vo.MissionAction;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.mission.service.MissionProgressService;
import com.example.server.domain.reward.dto.response.RewardResultResponse;
import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.reward.service.command.RewardType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.quiz.dto.request.QuizSubmitRequest;
import com.example.server.domain.quiz.dto.response.QuizChoiceResponse;
import com.example.server.domain.quiz.dto.response.QuizQuestionResponse;
import com.example.server.domain.quiz.dto.response.QuizResultResponse;
import com.example.server.domain.quiz.dto.response.QuizSubmitResponse;
import com.example.server.domain.quiz.entity.Quiz;
import com.example.server.domain.quiz.entity.QuizChoice;
import com.example.server.domain.quiz.entity.QuizSolve;
import com.example.server.domain.quiz.repository.QuizChoiceRepository;
import com.example.server.domain.quiz.repository.QuizRepository;
import com.example.server.domain.quiz.repository.QuizSolveRepository;
import com.example.server.domain.reward.dto.response.LevelUpInfo;
import com.example.server.domain.reward.dto.response.RewardResponse;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.BadRequestException;
import com.example.server.global.exception.model.ConflictException;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.exception.model.NotFoundException;
import com.example.server.global.storage.StorageConfig;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class QuizService {

	private final QuizRepository quizRepository;
	private final QuizChoiceRepository quizChoiceRepository;
	private final UserRepository userRepository;
	private final QuizSolveRepository quizSolveRepository;
	private final ReadContentRepository readContentRepository;
	private final StorageConfig storageConfig;
	private final MissionProgressService missionProgressService;
	private final RewardService rewardService;
	private final AttendanceService attendanceService;
	private final NextContentService nextContentService;

	/**
	 * 퀴즈 문제지 출제
	 */
	public QuizQuestionResponse getQuiz(Long userId, Long contentId) {
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));

		ContentLevel quizDiff = user.getContentLevel();

		Quiz quiz = quizRepository.findQuiz(contentId, quizDiff)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.QUIZ_NOT_FOUND_FOR_CONTENT_LEVEL));

		List<QuizChoiceResponse> choices = quizChoiceRepository.findByQuiz_QuizIdOrderByChoiceNoAsc(quiz.getQuizId())
			.stream()
			.map(QuizChoiceResponse::from)
			.toList();

		return QuizQuestionResponse.of(quiz, choices);
	}

	/**
	 * 퀴즈 정답 검증 및 보상 지급
	 */
	@Transactional
	public QuizSubmitResponse submit(Long userId, QuizSubmitRequest request) {

		// 트랜잭션 첫 쿼리로 유저 락 → 같은 유저의 동시 제출은 순서대로 처리
		User user = userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));

		Quiz quiz = quizRepository.findById(request.getQuizId())
				.orElseThrow(() -> new NotFoundException(ErrorMessage.QUIZ_NOT_FOUND));

		Content content = quiz.getContent();

		if (content == null) {
			throw new NeurousException(ErrorMessage.CONTENT_NOT_FOUND);
		}

		QuizChoice selected = quizChoiceRepository
				.findByQuiz_QuizIdAndChoiceNo(request.getQuizId(), request.getSelectedNo())
				.orElseThrow(() -> new BadRequestException(ErrorMessage.QUIZ_INVALID_CHOICE));

		boolean isAnswerCorrect = selected.isCorrect();

		ReadContent readContent = getOrCreateReadContent(user, content);

		if (quizSolveRepository.existsByUser_IdAndReadContent_Content_ContentId(userId, content.getContentId())) {
			throw new ConflictException(ErrorMessage.QUIZ_ALREADY_SOLVED);
		}

		quizSolveRepository.save(QuizSolve.of(
				user,
				readContent,
				quiz.getQuizId(),
				request.getSelectedNo(),
				isAnswerCorrect,
				LocalDateTime.now()
		));

		// 이번 제출로 지급할 보상 모으기
		List<RewardType> rewardTypes = new ArrayList<>();
		rewardTypes.add(isAnswerCorrect ? RewardType.QUIZ_CORRECT : RewardType.QUIZ_WRONG);

		// 출석: 글을 다 읽고 퀴즈까지 푼 경우(학습 1회)만 인정
		if (readContent.isCompleted()) {
			rewardTypes.addAll(attendanceService.checkInToday(user, LocalDate.now()));
		}

		// 미션
		rewardTypes.addAll(missionProgressService.record(user, isAnswerCorrect
				? MissionAction.QUIZ_CORRECT
				: MissionAction.QUIZ_SUBMIT));

		// 보상 한 번에 지급 및 레벨업 체크
		RewardResultResponse reward = rewardService.grant(user, rewardTypes);

		QuizChoice correct = quizChoiceRepository.findByQuiz_QuizIdAndIsCorrectTrue(request.getQuizId())
				.orElseThrow(() -> new NeurousException(ErrorMessage.QUIZ_CORRECT_ANSWER_NOT_CONFIGURED));

		QuizResultResponse quizResultResponse = QuizResultResponse.builder()
				.quizId(request.getQuizId())
				.selectedNo(request.getSelectedNo())
				.isAnswerCorrect(isAnswerCorrect)
				.correctChoiceNo(correct.getChoiceNo())
				.correctChoiceText(correct.getChoiceText())
				.build();

		// 기존 필드(rewardResponse, userLevelInformation)는 구버전 앱을 위해 유지
		boolean isLevelUp = reward.isLevelUp();
		LevelUpInfo levelUpInfo = isLevelUp ? LevelUpInfo.of(
				storageConfig.getProfileUrl(user.getProfileImgFileName()),
				user.getCharacterLevel().toString(),
				user.getCharacterLevel().getCharacterName()
		) : null;

		return QuizSubmitResponse.builder()
				.quizResultResponse(quizResultResponse)
				.rewardResponse(new RewardResponse(reward.earnedPoint(), reward.earnedExp()))
				.userLevelInformation(levelUpInfo)
				.reward(reward)
				.nextContentId(nextContentService.findNextContentId(user, content))
				.build();
	}

	private ReadContent getOrCreateReadContent(User user, Content content) {
		return readContentRepository
				.findTopByUser_IdAndContent_ContentIdOrderByReadAtDesc(user.getId(), content.getContentId())
				.orElseGet(() -> readContentRepository.save(ReadContent.of(user, content)));
	}
}

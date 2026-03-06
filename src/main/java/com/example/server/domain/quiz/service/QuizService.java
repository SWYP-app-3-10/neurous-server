package com.example.server.domain.quiz.service;

import java.time.LocalDateTime;
import java.util.List;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.repository.MissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.mission.entity.vo.MissionType;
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
import com.example.server.domain.reward.entity.RewardHistory;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.CalculatePointAndExp;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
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
	private final RewardHistoryRepository rewardHistoryRepository;
	private final StorageConfig storageConfig;
	private final MissionRepository missionRepository;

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

		User user = userRepository.findById(userId)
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

		// 미션 상태 업데이트
		missionRepository.findByUserAndMissionType(user, MissionType.QUIZ_SOLVE)
				.ifPresent(Mission::updateProgress);
		missionRepository.findByUserAndMissionType(user, MissionType.EXPLORE_READ)
				.ifPresent(Mission::updateProgress);

		// 퀴즈 보상 지급 및 레벨업 체크
		CalculatePointAndExp calculatePointAndExp = calculateEarnedPointAndExp(isAnswerCorrect, user);

		// 완독 처리 및 완독 보상 지급
		boolean isCompletionLevelUp = false;
		if (!readContent.isCompleted()) {
			readContent.complete();

			isCompletionLevelUp = user.addPointAndExp(0, PointExperienceProvisionInformation.COMPLETE_READ_CONTENT_EXP);
			rewardHistoryRepository.save(RewardHistory.create(
					user, 0,
					PointExperienceProvisionInformation.COMPLETE_READ_CONTENT_EXP,
					HistoryMessage.READ_THE_CONTENT
			));
		}

		QuizChoice correct = quizChoiceRepository.findByQuiz_QuizIdAndIsCorrectTrue(request.getQuizId())
				.orElseThrow(() -> new NeurousException(ErrorMessage.QUIZ_CORRECT_ANSWER_NOT_CONFIGURED));

		QuizResultResponse quizResultResponse = QuizResultResponse.builder()
				.quizId(request.getQuizId())
				.selectedNo(request.getSelectedNo())
				.isAnswerCorrect(isAnswerCorrect)
				.correctChoiceNo(correct.getChoiceNo())
				.correctChoiceText(correct.getChoiceText())
				.build();

		// 퀴즈 보상 레벨업 OR 완독 보상 레벨업 둘 중 하나라도 발생하면 레벨업 처리
		boolean isLevelUp = calculatePointAndExp.isLevelUp() || isCompletionLevelUp;
		LevelUpInfo levelUpInfo = isLevelUp ? LevelUpInfo.of(
				storageConfig.getProfileUrl(user.getProfileImgFileName()),
				user.getCharacterLevel().toString(),
				user.getCharacterLevel().getCharacterName()
		) : null;

		return QuizSubmitResponse.builder()
				.quizResultResponse(quizResultResponse)
				.rewardResponse(calculatePointAndExp.rewardResponse())
				.userLevelInformation(levelUpInfo)
				.build();
	}

	private ReadContent getOrCreateReadContent(User user, Content content) {
		return readContentRepository
				.findTopByUser_IdAndContent_ContentIdOrderByReadAtDesc(user.getId(), content.getContentId())
				.orElseGet(() -> readContentRepository.save(ReadContent.of(user, content)));
	}

	private CalculatePointAndExp calculateEarnedPointAndExp(boolean isAnswerCorrect, User user) {

		if (isAnswerCorrect) {
			missionRepository.findByUserAndMissionType(user, MissionType.READ_CONTENT_CHECK)
					.ifPresent(Mission::updateProgress);
		}

		int point = isAnswerCorrect ? PointExperienceProvisionInformation.CORRECT_ANSWER_POINT
			: PointExperienceProvisionInformation.WRONG_ANSWER_POINT;

		int exp = isAnswerCorrect ? PointExperienceProvisionInformation.CORRECT_ANSWER_EXPERIENCE
			: PointExperienceProvisionInformation.WRONG_ANSWER_EXPERIENCE;

		HistoryMessage message = isAnswerCorrect ? HistoryMessage.QUIZ_ANSWERS : HistoryMessage.QUIZ_CHALLENGE;

		rewardHistoryRepository.save(RewardHistory.create(user, point, exp, message));

		boolean isLevelUp = user.addPointAndExp(point, exp);

		return CalculatePointAndExp.of(new RewardResponse(point, exp), isLevelUp);
	}
}

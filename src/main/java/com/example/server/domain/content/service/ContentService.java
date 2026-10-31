package com.example.server.domain.content.service;

import java.time.LocalDateTime;
import java.util.*;

import com.example.server.domain.content.dto.response.*;
import com.example.server.domain.mission.entity.vo.MissionAction;
import com.example.server.domain.mission.service.MissionProgressService;
import com.example.server.domain.reward.dto.response.RewardResultResponse;
import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.reward.service.command.RewardType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.attendance.service.AttendanceService;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.ContentDifficultyEvaluation;
import com.example.server.domain.content.entity.DifficultyBasetime;
import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentDifficulty;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.entity.vo.DifficultyRecommend;
import com.example.server.domain.content.repository.ContentDifficultyEvaluationRepository;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.DifficultyBasetimeRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.content.service.command.DifficultyRecommendConfig;
import com.example.server.domain.content.service.command.ReadableContentLimitsInfo;
import com.example.server.domain.content.service.command.RequestRecommendContentMessage;
import com.example.server.domain.quiz.dto.response.QuizChoiceResponse;
import com.example.server.domain.quiz.dto.response.ReadContentDetailResponse;
import com.example.server.domain.quiz.dto.response.SolvedQuizResponse;
import com.example.server.domain.quiz.entity.Quiz;
import com.example.server.domain.quiz.entity.QuizChoice;
import com.example.server.domain.quiz.repository.QuizChoiceRepository;
import com.example.server.domain.quiz.repository.QuizRepository;
import com.example.server.domain.quiz.repository.QuizSolveRepository;
import com.example.server.domain.reward.entity.RewardHistory;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.Level;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.BadRequestException;
import com.example.server.global.exception.model.ConflictException;
import com.example.server.global.exception.model.NotFoundException;

import lombok.RequiredArgsConstructor;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ContentService {

	private final ContentRepository contentRepository;
	private final UserRepository userRepository;
	private final ReadContentRepository readContentRepository;
	private final ContentDifficultyEvaluationRepository contentDifficultyEvaluationRepository;
	private final DifficultyBasetimeRepository difficultyBasetimeRepository;
	private final QuizSolveRepository quizSolveRepository;
	private final QuizRepository quizRepository;
	private final QuizChoiceRepository quizChoiceRepository;
	private final MissionProgressService missionProgressService;
	private final AttendanceService attendanceService;
	private final RewardService rewardService;

	// 출석은 자기 트랜잭션(REQUIRES_NEW)에서 먼저 끝내고, 그 뒤에 조회한다.
	// 바깥 트랜잭션이나 조회가 커넥션을 잡은 채로 출석 트랜잭션을 열면
	// 요청 하나가 커넥션 2개를 써서, 동시 요청이 풀 크기만큼 오면 풀이 고갈된다.
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public ExploreResponse getExplore(Long userId, int page, int size) {

		// 반드시 이 메서드의 첫 DB 작업이어야 한다
		RewardResultResponse attendanceReward = rewardAttendance(userId);

		ContentLevel userLevel = getUserContentLevel(userId);

		List<Content> all = new ArrayList<>();

		int fetchSizePerCategory = Math.max(10, (page + 1) * size);

		for (ContentCategory contentCategory : ContentCategory.values()) {
			List<Content> contents =
					contentRepository.findByCategoryAndLevel(userLevel, contentCategory, PageRequest.of(0, fetchSizePerCategory));
			all.addAll(contents);
		}

		List<ContentResponse> result = all.stream()
				.skip((long) page * size)
				.limit(size)
				.map(c -> {
					boolean isRead = readContentRepository
							.existsByUser_IdAndContent_ContentId(userId, c.getContentId());
					return ContentResponse.from(c, isRead);
				})
				.toList();

		return ExploreResponse.builder()
				.contents(result)
				.attendanceReward(attendanceReward)
				.build();
	}

	public ExploreResponse getExploreByCategory(Long userId, ContentCategory category, int page, int size) {

		ContentLevel userLevel = getUserContentLevel(userId);

		int fetchSize = Math.max(10, (page + 1) * size);

		List<Content> contents = contentRepository.findByCategoryAndLevel(
				userLevel,
				category,
				PageRequest.of(0, fetchSize)
		);

		List<ContentResponse> result = contents.stream()
				.skip((long) page * size)
				.limit(size)
				.map(c -> {
					boolean isRead = readContentRepository
							.existsByUser_IdAndContent_ContentId(userId, c.getContentId());
					return ContentResponse.from(c, isRead);
				})
				.toList();

		return ExploreResponse.builder()
				.contents(result)
				.build();
	}

	// 컨텐츠 상세 정보 조회
	@Transactional
	public ContentDetailResponse getContentDetailWithCount(Long userId, Long contentId, boolean isFromHome) {
		// 트랜잭션 첫 쿼리로 유저 락 → 같은 유저의 동시 진입은 순서대로 처리
		User user = userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));

		// 조회수 증가로 글 행의 배타 락을 먼저 잡는다.
		// 읽기 기록 저장(외래 키 검사로 글 행에 공유 락)보다 늦게 하면,
		// 같은 글에 동시에 들어온 요청끼리 서로의 공유 락을 기다리다 데드락이 난다.
		contentRepository.incrementHits(contentId);

		Content content = findContentById(contentId);

		// 완독 여부만 조회한다. ReadContent 엔티티를 불러오면 @OneToOne 반대편(퀴즈 풀이, 난이도 평가)까지 조회된다
		Boolean completed = readContentRepository.findCompletedByUserIdAndContentId(userId, contentId)
				.orElse(null);

		RewardResultResponse reward = null;
		if (completed == null) {
			// 처음 읽는 글: 무료 횟수 차감 + 기록 생성 + 완독 보상
			user.incrementReadCount();
			ReadContent readContent = readContentRepository.save(ReadContent.of(user, content));
			readContent.complete();
			reward = rewardService.grant(user, List.of(RewardType.READ_CONTENT));
		} else if (!completed) {
			// 포인트/광고로 해금만 한 글: 완독 처리 + 완독 보상 (무료 횟수 차감 없음)
			ReadContent readContent = readContentRepository.findByUser_IdAndContent_ContentId(userId, contentId)
					.orElseThrow();
			readContent.complete();
			reward = rewardService.grant(user, List.of(RewardType.READ_CONTENT));
		}
		// completed == true: 이미 완독한 글이라 아무것도 하지 않는다

		missionProgressService.record(user, isFromHome
				? MissionAction.HOME_CONTENT_READ
				: MissionAction.CONTENT_READ);

		return ContentDetailResponse.from(content, reward);
	}

	// 타이틀로 컨텐츠 검색
	@Transactional
	public List<ContentResponse> search(Long userId, String keyword, int page) {
		String k = (keyword == null) ? "" : keyword.trim();
		if (k.isEmpty())
			return List.of();

		ContentLevel level = getUserContentLevel(userId);

		List<Content> searchResults = contentRepository.searchByTitle(
				level, k, PageRequest.of(page, 10));

		return searchResults.stream()
				.map(c -> {
					boolean isRead = readContentRepository
							.existsByUser_IdAndContent_ContentId(userId, c.getContentId());
					return ContentResponse.from(c, isRead);
				})
				.toList();
	}


	// 읽은 글 상세
	public ReadContentDetailResponse getReadContentDetail(Long userId, Long contentId) {

		ContentDetailResponse contentDetail = getContentDetailWithCount(userId, contentId, false);

		return quizSolveRepository.findByUser_IdAndReadContent_Content_ContentId(userId, contentId)
			.map(solve -> {
				Quiz quiz = quizRepository.findById(solve.getQuizId())
					.orElseThrow(() -> new NotFoundException(ErrorMessage.QUIZ_NOT_FOUND));

				List<QuizChoiceResponse> choices = quizChoiceRepository.findByQuiz_QuizIdOrderByChoiceNoAsc(
						quiz.getQuizId())
					.stream()
					.map(QuizChoiceResponse::from)
					.toList();

				QuizChoice correct = quizChoiceRepository.findByQuiz_QuizIdAndIsCorrectTrue(quiz.getQuizId())
					.orElseThrow(() -> new NotFoundException(ErrorMessage.QUIZ_CORRECT_CHOICE_NOT_FOUND));

				SolvedQuizResponse solvedQuiz = SolvedQuizResponse.of(
					quiz.getQuizId(),
					contentId,
					quiz.getQuestion(),
					choices,
					solve.getSelectedNo(),
					correct.getChoiceNo(),
					solve.isAnswerCorrect(),
					solve.getSolvedAt()
				);

				return ReadContentDetailResponse.of(contentDetail, solvedQuiz);
			})
			.orElseGet(() -> {
				return ReadContentDetailResponse.of(contentDetail, null);
			});
	}

	//컨텐츠 읽기 권한 확인
	public ContentAccessResponse checkContentReadAccess(Long userId, Long contentId) {
		User user = findUserById(userId);
		int todayReadCount = user.getCountReadContent();

		if (isReadContent(userId, contentId)) {
			return ContentAccessResponse.ofReadable(user.getPoint());
		}

		int limit = ReadableContentLimitsInfo.FREE_READ_LIMIT.getLimit();

		if (todayReadCount >= limit) {
			return resolvePointOrAdResponse(user);
		}

		return ContentAccessResponse.ofReadable(user.getPoint());
	}

	//포인트 상태 파악 (부족 -> 광고 , 가능 -> 포인트 사용)
	private ContentAccessResponse resolvePointOrAdResponse(User user) {
		int currentUserPoint = user.getPoint();
		int needPoint = PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

		if (currentUserPoint >= needPoint) {
			return ContentAccessResponse.ofUsePoint(currentUserPoint, needPoint);
		} else {
			int lackOfPoints = needPoint - currentUserPoint;
			return ContentAccessResponse.ofUseAd(
					currentUserPoint,
					needPoint,
					lackOfPoints,
					PointExperienceProvisionInformation.WATCH_AD_REWARDS_POINT
			);
		}
	}

	public PurchaseResultResponse purchaseContentByPoint(Long userId, Long contentId) {
		// 트랜잭션 첫 쿼리로 유저 락 → 같은 유저의 동시 구매는 순서대로 처리
		User user = findUserByIdForUpdate(userId);

		// 이미 해금된 글이면 차감 없이 종료
		if (isReadContent(userId, contentId)) {
			return PurchaseResultResponse.alreadyOwned(user.getPoint());
		}

		return purchaseContentProcess(user, contentId, null);
	}

	@Transactional
	public PurchaseResultResponse watchAdAndRewardUnLockContent(Long userId, Long contentId) {
		User user = findUserByIdForUpdate(userId);

		// 이미 해금된 글이면 보상 없이 종료
		if (isReadContent(userId, contentId)) {
			log.info("이미 해금된 컨텐츠의 광고 보상 요청: userId={}, contentId={}", userId, contentId);
			return PurchaseResultResponse.alreadyOwned(user.getPoint());
		}

		RewardResultResponse reward = rewardService.grant(user, List.of(RewardType.WATCH_AD));

		return purchaseContentProcess(user, contentId, reward);
	}

	// 공통 결제 로직 (포인트 차감 및 읽기 권한 부여)
	// 호출하는 쪽에서 락을 잡고, 이미 해금된 글이 아닌지 확인한 뒤 호출해야 함
	private PurchaseResultResponse purchaseContentProcess(User user, Long contentId, RewardResultResponse reward) {
		Content content = findContentById(contentId);

		int needPoint = PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

		// 포인트 부족 체크
		if (user.getPoint() < needPoint) {
			throw new BadRequestException(ErrorMessage.NOT_ENOUGH_POINT);
		}

		user.addPointAndExp(-needPoint, 0);
		readContentRepository.save(ReadContent.of(user, content));

		return PurchaseResultResponse.purchased(needPoint, user.getPoint(), reward);
	}

	/**
	 * 컨텐츠 난이도 / 레벨
	 */

	@Transactional
	public DifficultyRecommendResponse requestRecommendContentLevel(Long userId) {

		DifficultyBasetime baseTime = findDifficultyBaseTimeByUserId(userId);

		User user = findUserById(userId);
		Level currentLevel = user.getLevel();
		LocalDateTime since = baseTime.getBaseTime();

		long totalCount = contentDifficultyEvaluationRepository.countByUserIdAfter(userId, since);

		// 20회 미만이면 모댤 표시 안함
		if (totalCount < DifficultyRecommendConfig.BASE_TOTAL_COUNT) {
			return DifficultyRecommendResponse.noDisplay();
		}

		long maintenanceCount = contentDifficultyEvaluationRepository.countByUserIdAndDifficultyAfter(
			userId, ContentDifficulty.MEDIUM, since);

		// 유지 기준(9회) 이상이면 모댤 표시 안함
		if (maintenanceCount >= DifficultyRecommendConfig.MAINTENANCE_REFERENCE) {
			return DifficultyRecommendResponse.noDisplay();
		}

		long hardCount = contentDifficultyEvaluationRepository.countByUserIdAndDifficultyAfter(
			userId, ContentDifficulty.HARD, since);
		long easyCount = contentDifficultyEvaluationRepository.countByUserIdAndDifficultyAfter(
			userId, ContentDifficulty.EASY, since);

		if (hardCount >= DifficultyRecommendConfig.DECREASE_THRESHOLD) {
			return RequestRecommendContentMessage.RECOMMEND_DECREASE_BEGINNER_MESSAGE
				.choiceRecommendDecrease(currentLevel)
				.map(recommend -> DifficultyRecommendResponse.display(DifficultyRecommend.DECREASE, recommend))
				.orElseGet(DifficultyRecommendResponse::noDisplay);
		}

		if (easyCount >= DifficultyRecommendConfig.INCREASE_THRESHOLD) {
			return RequestRecommendContentMessage.RECOMMEND_INCREASE_MESSAGE
				.choiceRecommendIncrease(currentLevel)
				.map(recommend -> DifficultyRecommendResponse.display(DifficultyRecommend.INCREASE, recommend))
				.orElseGet(DifficultyRecommendResponse::noDisplay);
		}

		return DifficultyRecommendResponse.noDisplay();
	}

	//컨텐츠 난이도 변경 선택
	@Transactional
	public void changeUserLevel(Long userId, Level level) {

		DifficultyBasetime baseTime = findDifficultyBaseTimeByUserId(userId);
		User user = findUserById(userId);

		//중복 클릭 방지
		if (baseTime.getBaseTime().isAfter(LocalDateTime.now().minusSeconds(5))) {
			throw new BadRequestException(ErrorMessage.ALREADY_LEVEL_CHANGE);
		}

		//레벨 변경
		user.changeLevel(level);
		baseTime.updateBaseTime(LocalDateTime.now());
	}

	//컨텐츠 난이도 평가 (퀴즈 풀이 후 모댤)
	@Transactional
	public void contentDifficultyAssessment(Long userId, Long contentId, ContentDifficulty difficulty) {

		ReadContent readContent = findReadContentByContentIdAndCheckContentDifficulty(userId, contentId);

		ContentDifficultyEvaluation evaluationResult = ContentDifficultyEvaluation.create(
			readContent,
			difficulty
		);

		contentDifficultyEvaluationRepository.save(evaluationResult);

	}

	//ReadContent + 난이도 평가 여부 조회
	public ReadContent findReadContentByContentIdAndCheckContentDifficulty(Long userId, Long contentId) {

		ReadContent readContent = readContentRepository.findByUser_IdAndContent_ContentId(userId, contentId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.READ_RECORD_NOT_FOUND));

		if (contentDifficultyEvaluationRepository.existsByReadContent_ReadContentId(readContent.getReadContentId())) {
			throw new ConflictException(ErrorMessage.CONTENT_ALREADY_EVALUATED);
		}

		return readContent;
	}

	private User findUserById(Long userId) {
		return userRepository.findById(userId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
	}

	private DifficultyBasetime findDifficultyBaseTimeByUserId(Long userId) {
		return difficultyBasetimeRepository.findByUserId(userId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.CONTENT_DIFFICULTY_ASSESSMENT_NOT_FOUND));
	}

	//컨텐츠 읽은 여부 체크
	private boolean isReadContent(Long userId, Long contentId) {
		return readContentRepository.existsByUser_IdAndContent_ContentId(userId, contentId);
	}

	//Content 조회
	private Content findContentById(Long contentId) {
		return contentRepository.findById(contentId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.CONTENT_NOT_FOUND));
	}

	//읽은 컨텐츠 조회
	private ReadContent findReadContentById(Long userId, Long contentId) {
		return readContentRepository.findByUser_IdAndContent_ContentId(userId, contentId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.READ_RECORD_NOT_FOUND));
	}

	//객체 타입 일치
	private ContentLevel getUserContentLevel(Long userId) {
		return userRepository.findLevelByUserId(userId)
			.map(obj -> {
				try {
					return ContentLevel.valueOf(obj.toString());
				} catch (Exception e) {
					return ContentLevel.BEGINNER; // 매핑 실패 시 기본값
				}
			})
			.orElse(ContentLevel.BEGINNER);
	}

	// 출석 보상 (별도 트랜잭션). 출석 처리에 실패해도 탐색 화면은 정상 응답
	private RewardResultResponse rewardAttendance(Long userId) {
		try {
			return attendanceService.providedAttendanceRewardToday(LocalDateTime.now(), userId);
		} catch (Exception e) {
			log.error("출석 보상 처리 실패: userId={}", userId, e);
			return null;
		}
	}

	private User findUserByIdForUpdate(Long userId) {
		return userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
	}
}

package com.example.server.domain.attendance.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.attendance.dto.WeeklyAttendanceResponse;
import com.example.server.domain.attendance.entity.Attendance;
import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.reward.dto.response.RewardResultResponse;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class AttendanceService {

	private final UserRepository userRepository;
	private final RewardHistoryRepository rewardHistoryRepository;
	private final AttendanceRepository attendanceRepository;
	private final RewardService rewardService;

	// 당일 출석 리워드 지급 (앱 접속하면 자동으로)
	// 탐색 조회와 분리된 트랜잭션: 출석 처리에 문제가 생겨도 탐색 화면은 영향받지 않음
	// 이번 호출에서 지급했으면 결과를, 이미 출석했으면 null을 돌려줌
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public RewardResultResponse providedAttendanceRewardToday(LocalDateTime attendanceTime, Long userId) {
		// 트랜잭션 첫 쿼리로 유저 락 → 같은 유저의 동시 요청은 순서대로 처리
		User user = findUserByIdForUpdate(userId);
		LocalDate attendanceDate = attendanceTime.toLocalDate();

		if (attendanceRepository.existsByUserIdAndAttendanceDate(userId, attendanceDate)) {
			return null;
		}

		attendanceRepository.save(Attendance.create(user, attendanceDate));

		return rewardService.grant(user, List.of(RewardType.ATTENDANCE_TODAY));
	}

	// 주간 출석 보너스 지급 (월요일 배치에서 유저별로 호출)
	// 이번 주(lastMonday 다음 주 월요일 0시 이후)에 이미 지급했으면 건너뜀
	public boolean rewardWeeklyAttendance(Long userId, LocalDate lastMonday) {
		User user = findUserByIdForUpdate(userId);

		LocalDateTime thisWeekStart = lastMonday.plusWeeks(1).atStartOfDay();
		boolean alreadyRewarded = rewardHistoryRepository.existsByUserIdAndReasonAndCreatedAtGreaterThanEqual(
				userId, HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK, thisWeekStart);

		if (alreadyRewarded) {
			return false;
		}

		rewardService.grant(user, List.of(RewardType.ATTENDANCE_WEEK));
		return true;
	}

	//주간 사용자 출석 기록
	public WeeklyAttendanceResponse getWeeklyAttendanceStatus(Long userId) {

		LocalDate today = LocalDate.now();
		LocalDate startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		LocalDate endOfWeek = startOfWeek.plusDays(6);

		List<Attendance> attendanceList = attendanceRepository.findAllByUserIdAndAttendanceDateBetween(
				userId, startOfWeek, endOfWeek
		);

		Set<LocalDate> attendedDates = attendanceList.stream()
				.map(Attendance::getAttendanceDate)
				.collect(Collectors.toSet());

		return WeeklyAttendanceResponse.of(attendedDates, startOfWeek);
	}

	public User findUserById(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
	}
	private User findUserByIdForUpdate(Long userId) {
		return userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
	}
}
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

	// 학습(읽기 + 퀴즈) 1회를 마쳤을 때 호출. 오늘 첫 학습이면 출석을 저장하고 지급할 보상 종류를 돌려준다
	// 보상 지급은 호출하는 쪽에서 다른 보상과 함께 grant()로 한 번에 처리한다
	// 호출하는 쪽 트랜잭션에서 findByIdForUpdate로 락을 잡은 User를 넘겨야 함
	@Transactional(propagation = Propagation.MANDATORY)
	public List<RewardType> checkInToday(User user, LocalDate today) {
		if (attendanceRepository.existsByUserIdAndAttendanceDate(user.getId(), today)) {
			return List.of();
		}

		attendanceRepository.save(Attendance.create(user, today));
		return List.of(RewardType.ATTENDANCE_TODAY);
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
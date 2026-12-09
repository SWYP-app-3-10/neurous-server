package com.example.server.domain.attendance.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.attendance.dto.WeeklyAttendanceResponse;
import com.example.server.domain.attendance.entity.Attendance;
import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class AttendanceService {

	private final AttendanceRepository attendanceRepository;

	private static final int DAYS_OF_WEEK = 7;

	// 학습(읽기 + 퀴즈) 1회를 마쳤을 때 호출. 오늘 첫 학습이면 출석을 저장하고 지급할 보상 종류를 돌려준다
	// 이번 주(월~일)를 모두 출석하는 날(일요일)에는 주간 보너스도 함께 돌려준다
	// 보상 지급은 호출하는 쪽에서 다른 보상과 함께 grant()로 한 번에 처리한다
	// 호출하는 쪽 트랜잭션에서 findByIdForUpdate로 락을 잡은 User를 넘겨야 함
	@Transactional(propagation = Propagation.MANDATORY)
	public List<RewardType> checkInToday(User user, LocalDate today) {
		if (attendanceRepository.existsByUserIdAndAttendanceDate(user.getId(), today)) {
			return List.of();
		}

		attendanceRepository.save(Attendance.create(user, today));

		List<RewardType> rewards = new ArrayList<>();
		rewards.add(RewardType.ATTENDANCE_TODAY);

		if (isWeekCompleted(user.getId(), today)) {
			rewards.add(RewardType.ATTENDANCE_WEEK);
		}
		return rewards;
	}

	// 이번 주 월요일부터 오늘까지 매일 출석했는지 (일요일에만 7일이 될 수 있음)
	private boolean isWeekCompleted(Long userId, LocalDate today) {
		LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		return attendanceRepository.countByUserIdAndAttendanceDateBetween(userId, monday, today) == DAYS_OF_WEEK;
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
}
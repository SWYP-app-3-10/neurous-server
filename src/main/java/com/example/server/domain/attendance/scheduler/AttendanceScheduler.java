package com.example.server.domain.attendance.scheduler;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.attendance.service.AttendanceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceScheduler {

	private static final int DAYS_OF_WEEK = 7;

	private final AttendanceRepository attendanceRepository;
	private final AttendanceService attendanceService;

	/**
	 * 매주 월요일 00:00시 확인
	 * 지난주 월~일을 모두 출석한 유저에게 주간 보너스 지급
	 */
	@Scheduled(cron = "0 0 0 * * MON", zone = "Asia/Seoul")
	public void checkAttendanceForOneWeekAndResetAttendanceCount() {

		log.info("주간 출석 보상 프로세스 시작");

		LocalDate lastMonday = LocalDate.now()
				.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
				.minusWeeks(1);
		LocalDate lastSunday = lastMonday.plusDays(6);

		List<Long> userIds = attendanceRepository.findUserIdsAttendedEveryDay(lastMonday, lastSunday, DAYS_OF_WEEK);

		int rewardedCount = 0;
		for (Long userId : userIds) {
			// 유저마다 별도 트랜잭션: 한 명이 실패해도 나머지는 계속 지급
			try {
				if (attendanceService.rewardWeeklyAttendance(userId, lastMonday)) {
					rewardedCount++;
				}
			} catch (Exception e) {
				log.error("주간 보상 지급 실패: userId={}", userId, e);
			}
		}

		log.info("주간 보상 완료: 대상 {}명, 지급 {}명", userIds.size(), rewardedCount);
	}
}
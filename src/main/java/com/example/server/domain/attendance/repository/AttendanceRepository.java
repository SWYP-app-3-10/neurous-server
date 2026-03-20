package com.example.server.domain.attendance.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.server.domain.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

	//오늘 출석 여부 확인
	boolean existsByUserIdAndAttendanceDate(Long userId, LocalDate attendanceDate);

	//일주일 출석 데이터
	List<Attendance> findAllByUserIdAndAttendanceDateBetween(
		Long userId, LocalDate startDate, LocalDate endDate
	);

	//기간 안에 매일 출석한 유저 (유저+날짜 유니크라 출석 행 수 = 출석 일수)
	@Query("""
		SELECT a.user.id FROM Attendance a
		WHERE a.attendanceDate BETWEEN :startDate AND :endDate
		GROUP BY a.user.id
		HAVING COUNT(a) = :days
		""")
	List<Long> findUserIdsAttendedEveryDay(
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate,
			@Param("days") long days
	);
}

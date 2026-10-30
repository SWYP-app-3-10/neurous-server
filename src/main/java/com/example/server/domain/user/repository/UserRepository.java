package com.example.server.domain.user.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.UserInterest;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByProviderAndProviderId(OAuthProvider provider, String providerId);

	@Query("select u.level from User u where u.id = :userId")
	Optional<Object> findLevelByUserId(Long userId);

	//유저 관심사 추출
	@Query("""
		    SELECT ui FROM UserInterest ui 
		    JOIN FETCH ui.user 
		    WHERE ui.user.id = :userId 
		    ORDER BY ui.priority ASC
		""")
	List<UserInterest> findAllInterestsByUserId(@Param("userId") Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from User u where u.id = :userId")
	Optional<User> findByIdForUpdate(@Param("userId") Long userId);
}

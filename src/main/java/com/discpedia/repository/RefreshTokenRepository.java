package com.discpedia.repository;

import com.discpedia.entity.RefreshTokenEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

	Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

	List<RefreshTokenEntity> findByUserIdAndFamilyId(Long userId, String familyId);

	@Modifying
	@Query("delete from RefreshTokenEntity t where t.user.id = :userId")
	int deleteAllForUser(@Param("userId") long userId);
}

package com.discpedia.repository;

import com.discpedia.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

	Optional<UserEntity> findByProviderAndProviderId(String provider, String providerId);
}

package com.starlightstays.user.repository;

import com.starlightstays.user.entity.OtpToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findByTempTokenAndUsedFalse(String tempToken);
    Optional<OtpToken> findTopByEmailAndUsedFalseOrderByExpiresAtDesc(String email);
}

package com.learnhub.repository;

import com.learnhub.domain.AccountToken;
import com.learnhub.domain.AccountTokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHashAndType(String tokenHash, AccountTokenType type);

    long countByUserIdAndTypeAndCreatedAtAfter(Long userId, AccountTokenType type, Instant since);

    /** Invalidates every pending link of one kind for a user (a newer one replaces them, or it was used). */
    @Modifying
    @Query("update AccountToken t set t.usedAt = :now where t.user.id = :userId and t.type = :type and t.usedAt is null")
    int invalidate(@Param("userId") Long userId, @Param("type") AccountTokenType type, @Param("now") Instant now);
}

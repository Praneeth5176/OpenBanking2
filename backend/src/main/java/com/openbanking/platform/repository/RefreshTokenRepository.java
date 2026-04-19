package com.openbanking.platform.repository;

import com.openbanking.platform.entity.RefreshToken;
import java.util.Optional;

public interface RefreshTokenRepository extends BaseRepository<RefreshToken> {

    Optional<RefreshToken> findByTokenHashAndRevokedAtIsNull(String tokenHash);
}

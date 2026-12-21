package vn.iotstar.service;

import vn.iotstar.dto.TokenInfoDTO;

import java.util.List;

public interface TokenService {
    List<TokenInfoDTO> findMyTokens(Long userId);

    List<TokenInfoDTO> findAllTokens();

    void revokeTokenById(Long tokenId);

    void revokeTokenByIdForUser(Long tokenId, Long userId);
}

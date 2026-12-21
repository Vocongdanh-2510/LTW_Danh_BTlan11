package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.TokenInfoDTO;
import vn.iotstar.entity.Token;
import vn.iotstar.mapper.TokenMapper;
import vn.iotstar.repository.TokenRepository;
import vn.iotstar.service.TokenService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final TokenRepository tokenRepository;
    private final TokenMapper tokenMapper;

    @Override
    @Transactional(readOnly = true)
    public List<TokenInfoDTO> findMyTokens(Long userId) {
        return tokenRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(tokenMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TokenInfoDTO> findAllTokens() {
        return tokenRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(tokenMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public void revokeTokenById(Long tokenId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy token ID: " + tokenId));
        token.setRevoked(true);
        token.setExpired(true);
        tokenRepository.save(token);
    }

    @Override
    @Transactional
    public void revokeTokenByIdForUser(Long tokenId, Long userId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy token ID: " + tokenId));
        if (!token.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không có quyền thu hồi token của người dùng khác.");
        }
        token.setRevoked(true);
        token.setExpired(true);
        tokenRepository.save(token);
    }
}

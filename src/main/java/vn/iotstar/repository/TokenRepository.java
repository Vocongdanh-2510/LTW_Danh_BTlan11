package vn.iotstar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.iotstar.entity.Token;
import vn.iotstar.entity.TokenType;

import java.util.List;
import java.util.Optional;

public interface TokenRepository extends JpaRepository<Token, Long> {
    Optional<Token> findByJti(String jti);

    Optional<Token> findByToken(String token);

    @Query("""
            select t from Token t
            where t.user.id = :userId and t.revoked = false and t.expired = false
            """)
    List<Token> findAllValidTokensByUser(@Param("userId") Long userId);

    @Query("""
            select t from Token t
            where t.user.id = :userId and t.tokenType = :tokenType and t.revoked = false and t.expired = false
            """)
    List<Token> findAllValidTokensByUserAndType(@Param("userId") Long userId,
                                                @Param("tokenType") TokenType tokenType);

    List<Token> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Token> findAllByOrderByCreatedAtDesc();
}

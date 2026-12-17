package com.example.server.domain.auth.client;

import java.util.List;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.security.oauth.OAuthProperties;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class AppleIdentityTokenVerifier {

    private static final String APPLE_ISSUER = "https://appleid.apple.com";
    private static final String APPLE_JWK_SET_URI = "https://appleid.apple.com/auth/keys";

    private final NimbusJwtDecoder jwtDecoder;

    public AppleIdentityTokenVerifier(RestTemplate restTemplate, OAuthProperties oAuthProperties) {
        List<String> audiences = oAuthProperties.getApple().getAudiences();
        if (audiences == null || audiences.isEmpty()) {   // 비어 있으면 모든 애플 로그인이 실패하므로 기동 단계에서 막음
            throw new IllegalStateException("oauth.apple.audiences 설정이 필요합니다");
        }

        this.jwtDecoder = NimbusJwtDecoder.withJwkSetUri(APPLE_JWK_SET_URI)  // Apple 공개키로 서명 검증 (키는 캐시됨)
                .restOperations(restTemplate)
                .build();
        this.jwtDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(APPLE_ISSUER),           // iss 확인 + exp/nbf(만료) 확인
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,          // aud 가 우리 앱인지 확인
                        aud -> aud != null && aud.stream().anyMatch(audiences::contains))
        ));
    }

    public Jwt verify(String identityToken) {
        try {
            return jwtDecoder.decode(identityToken);
        } catch (BadJwtException e) {   // 서명 불일치, 만료, 발급자/대상 불일치, 형식 오류
            log.warn("[apple-login] identity token 검증 실패: {}", e.getMessage());
            throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
        } catch (JwtException e) {      // Apple 공개키를 받아오지 못함
            log.error("[apple-login] Apple 공개키 조회 실패", e);
            throw new NeurousException(ErrorMessage.OAUTH2_APPLE_API_ERROR, e);
        }
    }
}
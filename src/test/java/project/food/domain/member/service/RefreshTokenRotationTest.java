package project.food.domain.member.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import project.food.domain.member.dto.LoginRequestDto;
import project.food.domain.member.dto.LoginResponseDto;
import project.food.domain.member.dto.TokenRefreshRequestDto;
import project.food.domain.member.entity.Member;
import project.food.domain.member.repository.MemberRepository;
import project.food.global.exception.CustomException;
import project.food.global.exception.ErrorCode;
import project.food.support.IntegrationTestSupport;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static project.food.support.Concurrency.runConcurrently;

@DisplayName("Refresh Token Rotation")
class RefreshTokenRotationTest extends IntegrationTestSupport {

    private static final String EMAIL = "rotation@test.com";
    private static final String PASSWORD = "password1!";

    @Autowired private MemberService memberService;
    @Autowired private MemberRepository memberRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        memberRepository.save(Member.builder()
                .email(EMAIL).password(passwordEncoder.encode(PASSWORD))
                .name("tester").nickname("rotation").build());
    }

    private LoginResponseDto login() {
        return memberService.login(LoginRequestDto.builder().email(EMAIL).password(PASSWORD).build());
    }

    private LoginResponseDto refresh(String refreshToken) {
        return memberService.refreshToken(
                objectMapper.convertValue(Map.of("refreshToken", refreshToken), TokenRefreshRequestDto.class));
    }

    @Test
    @DisplayName("재발급 직후 이전 Refresh Token 을 다시 쓰면 거부된다 (같은 초에 재발급해도)")
    void oldRefreshTokenIsRejectedAfterRotation() {
        String old = login().getRefreshToken();

        String rotated = refresh(old).getRefreshToken();

        assertThat(rotated).isNotEqualTo(old);
        assertThatThrownBy(() -> refresh(old))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("같은 Refresh Token 으로 동시에 10번 재발급하면 1번만 성공한다")
    void concurrentRefreshWithSameTokenSucceedsOnce() throws Exception {
        String token = login().getRefreshToken();

        List<Throwable> errors = runConcurrently(10, i -> refresh(token));

        assertThat(errors).hasSize(9);
        assertThat(errors).allSatisfy(e ->
                assertThat(((CustomException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_TOKEN));
    }

    @Test
    @DisplayName("로그아웃 후에는 Refresh Token 으로 재발급할 수 없다")
    void refreshAfterLogoutIsRejected() {
        LoginResponseDto login = login();

        memberService.logout(login.getMember().getId());

        assertThatThrownBy(() -> refresh(login.getRefreshToken()))
                .isInstanceOf(CustomException.class);
    }
}

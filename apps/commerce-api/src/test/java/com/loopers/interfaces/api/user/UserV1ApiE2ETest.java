package com.loopers.interfaces.api.user;

import com.loopers.application.user.UserCommand;
import com.loopers.application.user.UserFacade;
import com.loopers.domain.user.Gender;
import com.loopers.interfaces.api.ApiResponse;
import com.loopers.utils.DatabaseCleanUp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserV1ApiE2ETest {

    private static final String ENDPOINT_SIGNUP = "/api/v1/users";
    private static final String ENDPOINT_ME = "/api/v1/users/me";
    private static final String ENDPOINT_CHANGE_PASSWORD = "/api/v1/users/me/password";

    private final TestRestTemplate testRestTemplate;
    private final UserFacade userFacade;
    private final DatabaseCleanUp databaseCleanUp;

    @Autowired
    public UserV1ApiE2ETest(
        TestRestTemplate testRestTemplate,
        UserFacade userFacade,
        DatabaseCleanUp databaseCleanUp
    ) {
        this.testRestTemplate = testRestTemplate;
        this.userFacade = userFacade;
        this.databaseCleanUp = databaseCleanUp;
    }

    @AfterEach
    void tearDown() {
        databaseCleanUp.truncateAllTables();
    }

    private static HttpHeaders authHeaders(String loginId, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Loopers-LoginId", loginId);
        headers.set("X-Loopers-LoginPw", password);
        return headers;
    }

    private static HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @DisplayName("POST /api/v1/users")
    @Nested
    class Signup {
        @DisplayName("회원 가입이 성공할 경우, 생성된 유저 정보를 응답으로 반환한다.")
        @Test
        void returnsCreatedUser_whenSignupSucceeds() {
            // arrange
            Map<String, Object> body = Map.of(
                "loginId", "user01",
                "password", "abcd12!@",
                "name", "홍길동",
                "birthDate", "1990-05-15",
                "email", "user@example.com",
                "gender", "MALE"
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, jsonHeaders());

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_SIGNUP, HttpMethod.POST, request, responseType);

            // assert
            assertAll(
                () -> assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED),
                () -> assertThat(response.getBody().data().loginId()).isEqualTo("user01"),
                () -> assertThat(response.getBody().data().name()).isEqualTo("홍길동"),
                () -> assertThat(response.getBody().data().email()).isEqualTo("user@example.com"),
                () -> assertThat(response.getBody().data().gender()).isEqualTo(Gender.MALE)
            );
        }

        @DisplayName("회원 가입 시에 성별이 없을 경우, 400 Bad Request 응답을 반환한다.")
        @Test
        void returnsBadRequest_whenGenderIsMissing() {
            // arrange
            Map<String, Object> body = Map.of(
                "loginId", "user01",
                "password", "abcd12!@",
                "name", "홍길동",
                "birthDate", "1990-05-15",
                "email", "user@example.com"
                // gender 누락
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, jsonHeaders());

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_SIGNUP, HttpMethod.POST, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }

        @DisplayName("이미 가입된 ID 로 회원가입 시도 시, 409 Conflict 응답을 반환한다.")
        @Test
        void returnsConflict_whenLoginIdAlreadyExists() {
            // arrange
            userFacade.signup(new UserCommand.Signup(
                "user01", "abcd12!@", "홍길동", "1990-05-15", "user@example.com", Gender.MALE
            ));
            Map<String, Object> body = Map.of(
                "loginId", "user01",
                "password", "wxyz98!@",
                "name", "이순신",
                "birthDate", "1985-01-01",
                "email", "another@example.com",
                "gender", "MALE"
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, jsonHeaders());

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_SIGNUP, HttpMethod.POST, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        }
    }

    @DisplayName("GET /api/v1/users/me")
    @Nested
    class GetMyInfo {
        @DisplayName("내 정보 조회에 성공할 경우, 해당하는 유저 정보를 응답으로 반환한다.")
        @Test
        void returnsUserInfo_whenAuthenticated() {
            // arrange
            userFacade.signup(new UserCommand.Signup(
                "user01", "abcd12!@", "홍길동", "1990-05-15", "user@example.com", Gender.MALE
            ));
            HttpEntity<Void> request = new HttpEntity<>(authHeaders("user01", "abcd12!@"));

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_ME, HttpMethod.GET, request, responseType);

            // assert
            assertAll(
                () -> assertThat(response.getStatusCode().is2xxSuccessful()).isTrue(),
                () -> assertThat(response.getBody().data().loginId()).isEqualTo("user01")
            );
        }

        @DisplayName("존재하지 않는 ID 로 조회할 경우, 404 Not Found 응답을 반환한다.")
        @Test
        void returnsNotFound_whenUserDoesNotExist() {
            // arrange
            HttpEntity<Void> request = new HttpEntity<>(authHeaders("ghost1", "abcd12!@"));

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_ME, HttpMethod.GET, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }

        @DisplayName("비밀번호가 일치하지 않을 경우, 401 Unauthorized 응답을 반환한다.")
        @Test
        void returnsUnauthorized_whenPasswordDoesNotMatch() {
            // arrange
            userFacade.signup(new UserCommand.Signup(
                "user01", "abcd12!@", "홍길동", "1990-05-15", "user@example.com", Gender.MALE
            ));
            HttpEntity<Void> request = new HttpEntity<>(authHeaders("user01", "wrong12!@"));

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_ME, HttpMethod.GET, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        @DisplayName("인증 헤더가 누락된 경우, 400 Bad Request 응답을 반환한다.")
        @Test
        void returnsBadRequest_whenHeaderIsMissing() {
            // arrange
            HttpEntity<Void> request = new HttpEntity<>(new HttpHeaders());

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_ME, HttpMethod.GET, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @DisplayName("PATCH /api/v1/users/me/password")
    @Nested
    class ChangePassword {
        @DisplayName("비밀번호 변경에 성공할 경우, 새 비밀번호로 인증이 가능하다.")
        @Test
        void changesPassword_whenAuthenticated() {
            // arrange
            userFacade.signup(new UserCommand.Signup(
                "user01", "abcd12!@", "홍길동", "1990-05-15", "user@example.com", Gender.MALE
            ));
            Map<String, Object> body = Map.of("newPassword", "newpw34$%");
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, authHeaders("user01", "abcd12!@"));

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_CHANGE_PASSWORD, HttpMethod.PATCH, request, responseType);

            // assert
            assertAll(
                () -> assertThat(response.getStatusCode().is2xxSuccessful()).isTrue(),
                () -> {
                    HttpEntity<Void> verifyRequest = new HttpEntity<>(authHeaders("user01", "newpw34$%"));
                    ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> verifyResponse =
                        testRestTemplate.exchange(ENDPOINT_ME, HttpMethod.GET, verifyRequest, responseType);
                    assertThat(verifyResponse.getStatusCode().is2xxSuccessful()).isTrue();
                }
            );
        }

        @DisplayName("현재 비밀번호가 틀린 경우, 401 Unauthorized 응답을 반환한다.")
        @Test
        void returnsUnauthorized_whenCurrentPasswordIsWrong() {
            // arrange
            userFacade.signup(new UserCommand.Signup(
                "user01", "abcd12!@", "홍길동", "1990-05-15", "user@example.com", Gender.MALE
            ));
            Map<String, Object> body = Map.of("newPassword", "newpw34$%");
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, authHeaders("user01", "wrong12!@"));

            // act
            ParameterizedTypeReference<ApiResponse<UserV1Dto.UserResponse>> responseType = new ParameterizedTypeReference<>() {};
            ResponseEntity<ApiResponse<UserV1Dto.UserResponse>> response =
                testRestTemplate.exchange(ENDPOINT_CHANGE_PASSWORD, HttpMethod.PATCH, request, responseType);

            // assert
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
    }
}

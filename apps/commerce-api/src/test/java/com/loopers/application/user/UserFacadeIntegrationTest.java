package com.loopers.application.user;

import com.loopers.domain.user.Gender;
import com.loopers.domain.user.UserModel;
import com.loopers.domain.user.UserService;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import com.loopers.utils.DatabaseCleanUp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
class UserFacadeIntegrationTest {

    @Autowired
    private UserFacade userFacade;

    @MockitoSpyBean
    private UserService userService;

    @Autowired
    private DatabaseCleanUp databaseCleanUp;

    @AfterEach
    void tearDown() {
        databaseCleanUp.truncateAllTables();
    }

    private static UserCommand.Signup signupCommand(String loginId) {
        return new UserCommand.Signup(
            loginId,
            "abcd12!@",
            "홍길동",
            "1990-05-15",
            loginId + "@example.com",
            Gender.MALE
        );
    }

    @DisplayName("회원가입 시,")
    @Nested
    class Signup {
        @DisplayName("User 저장이 수행된다.")
        @Test
        void invokesUserSave_whenSignupSucceeds() {
            // arrange
            UserCommand.Signup command = signupCommand("user01");

            // act
            UserInfo result = userFacade.signup(command);

            // assert
            assertAll(
                () -> assertThat(result.loginId()).isEqualTo("user01"),
                () -> verify(userService, times(1)).save(any(UserModel.class))
            );
        }

        @DisplayName("이미 가입된 ID 로 회원가입을 시도하면, CONFLICT 예외가 발생한다.")
        @Test
        void throwsConflict_whenLoginIdAlreadyExists() {
            // arrange
            userFacade.signup(signupCommand("user01"));
            UserCommand.Signup duplicate = signupCommand("user01");

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                userFacade.signup(duplicate);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.CONFLICT);
        }
    }

    @DisplayName("내 정보 조회 시,")
    @Nested
    class GetMyInfo {
        @DisplayName("올바른 인증 정보로 조회하면, 회원 정보를 반환한다.")
        @Test
        void returnsUserInfo_whenAuthenticated() {
            // arrange
            userFacade.signup(signupCommand("user01"));

            // act
            UserInfo result = userFacade.getMyInfo(new UserCommand.Authenticate("user01", "abcd12!@"));

            // assert
            assertAll(
                () -> assertThat(result.loginId()).isEqualTo("user01"),
                () -> assertThat(result.email()).isEqualTo("user01@example.com")
            );
        }

        @DisplayName("존재하지 않는 ID로 조회하면, NOT_FOUND 예외가 발생한다.")
        @Test
        void throwsNotFound_whenUserDoesNotExist() {
            // arrange
            UserCommand.Authenticate command = new UserCommand.Authenticate("ghost1", "abcd12!@");

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                userFacade.getMyInfo(command);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.NOT_FOUND);
        }

        @DisplayName("비밀번호가 일치하지 않으면, UNAUTHORIZED 예외가 발생한다.")
        @Test
        void throwsUnauthorized_whenPasswordDoesNotMatch() {
            // arrange
            userFacade.signup(signupCommand("user01"));
            UserCommand.Authenticate command = new UserCommand.Authenticate("user01", "wrong12!@");

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                userFacade.getMyInfo(command);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.UNAUTHORIZED);
        }
    }

    @DisplayName("비밀번호를 변경할 때,")
    @Nested
    class ChangePassword {
        @DisplayName("올바른 인증 정보로 변경하면, 변경된 비밀번호로 인증할 수 있다.")
        @Test
        void changesPassword_whenAuthenticated() {
            // arrange
            userFacade.signup(signupCommand("user01"));
            UserCommand.ChangePassword command = new UserCommand.ChangePassword("user01", "abcd12!@", "newpw34$%");

            // act
            userFacade.changePassword(command);

            // assert
            UserInfo result = userFacade.getMyInfo(new UserCommand.Authenticate("user01", "newpw34$%"));
            assertThat(result.loginId()).isEqualTo("user01");
        }
    }
}

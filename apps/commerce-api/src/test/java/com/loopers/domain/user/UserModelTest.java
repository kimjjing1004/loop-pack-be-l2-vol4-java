package com.loopers.domain.user;

import com.loopers.domain.user.vo.BirthDate;
import com.loopers.domain.user.vo.Email;
import com.loopers.domain.user.vo.LoginId;
import com.loopers.domain.user.vo.Name;
import com.loopers.domain.user.vo.Password;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserModelTest {

    private static final String VALID_HASH = "$2a$10$abcdefghijklmnopqrstuvABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @DisplayName("UserModel을 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("모든 필드가 유효하면, 정상적으로 생성된다.")
        @Test
        void createsUserModel_whenAllFieldsAreValid() {
            // arrange
            LoginId loginId = new LoginId("user01");
            Password password = new Password("abcd12!@");
            Name name = new Name("홍길동");
            BirthDate birthDate = new BirthDate("1990-05-15");
            Email email = new Email("user@example.com");
            Gender gender = Gender.MALE;

            // act
            UserModel user = new UserModel(loginId, password, name, birthDate, email, gender, VALID_HASH);

            // assert
            assertAll(
                () -> assertThat(user.getLoginId()).isEqualTo(loginId),
                () -> assertThat(user.getName()).isEqualTo(name),
                () -> assertThat(user.getBirthDate()).isEqualTo(birthDate),
                () -> assertThat(user.getEmail()).isEqualTo(email),
                () -> assertThat(user.getGender()).isEqualTo(gender),
                () -> assertThat(user.getPasswordHash()).isEqualTo(VALID_HASH)
            );
        }

        @DisplayName("비밀번호가 생년월일을 yyyyMMdd 형식으로 포함하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenPasswordContainsBirthDate() {
            // arrange
            LoginId loginId = new LoginId("user01");
            Password password = new Password("abc19900515!");
            Name name = new Name("홍길동");
            BirthDate birthDate = new BirthDate("1990-05-15");
            Email email = new Email("user@example.com");
            Gender gender = Gender.MALE;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new UserModel(loginId, password, name, birthDate, email, gender, VALID_HASH);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("Gender가 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenGenderIsNull() {
            // arrange
            LoginId loginId = new LoginId("user01");
            Password password = new Password("abcd12!@");
            Name name = new Name("홍길동");
            BirthDate birthDate = new BirthDate("1990-05-15");
            Email email = new Email("user@example.com");

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new UserModel(loginId, password, name, birthDate, email, null, VALID_HASH);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("passwordHash가 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenPasswordHashIsNull() {
            // arrange
            LoginId loginId = new LoginId("user01");
            Password password = new Password("abcd12!@");
            Name name = new Name("홍길동");
            BirthDate birthDate = new BirthDate("1990-05-15");
            Email email = new Email("user@example.com");
            Gender gender = Gender.MALE;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new UserModel(loginId, password, name, birthDate, email, gender, null);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("passwordHash가 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenPasswordHashIsBlank() {
            // arrange
            LoginId loginId = new LoginId("user01");
            Password password = new Password("abcd12!@");
            Name name = new Name("홍길동");
            BirthDate birthDate = new BirthDate("1990-05-15");
            Email email = new Email("user@example.com");
            Gender gender = Gender.MALE;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new UserModel(loginId, password, name, birthDate, email, gender, "   ");
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }

    @DisplayName("비밀번호를 변경할 때, ")
    @Nested
    class ChangePassword {
        @DisplayName("유효한 새 비밀번호와 해시가 주어지면, passwordHash가 갱신된다.")
        @Test
        void updatesPasswordHash_whenValidPasswordIsProvided() {
            // arrange
            UserModel user = createValidUser();
            Password newPassword = new Password("xyzw34$%");
            String newHash = "$2a$10$newhashabcdefghijklmnopqrstuvwxyz1234567890ABCDEFGHIJK";

            // act
            user.changePassword(newPassword, newHash);

            // assert
            assertThat(user.getPasswordHash()).isEqualTo(newHash);
        }

        @DisplayName("새 비밀번호가 생년월일을 yyyyMMdd 형식으로 포함하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenNewPasswordContainsBirthDate() {
            // arrange
            UserModel user = createValidUser();
            Password newPassword = new Password("xyz19900515@");
            String newHash = "$2a$10$newhashabcdefghijklmnopqrstuvwxyz1234567890ABCDEFGHIJK";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                user.changePassword(newPassword, newHash);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }

    private static UserModel createValidUser() {
        return new UserModel(
            new LoginId("user01"),
            new Password("abcd12!@"),
            new Name("홍길동"),
            new BirthDate("1990-05-15"),
            new Email("user@example.com"),
            Gender.MALE,
            VALID_HASH
        );
    }
}

package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordTest {
    @DisplayName("Password를 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("8자에 소문자, 숫자, 특수문자를 모두 포함하면, 정상적으로 생성된다.")
        @Test
        void createsPassword_whenMinLengthWithAllRequiredTypesIsProvided() {
            // arrange
            String value = "abcd12!@";

            // act
            Password password = new Password(value);

            // assert
            assertThat(password.getValue()).isEqualTo(value);
        }

        @DisplayName("16자에 소문자, 숫자, 특수문자를 모두 포함하면, 정상적으로 생성된다.")
        @Test
        void createsPassword_whenMaxLengthWithAllRequiredTypesIsProvided() {
            // arrange
            String value = "abcdefgh1234!@#$";

            // act
            Password password = new Password(value);

            // assert
            assertThat(password.getValue()).isEqualTo(value);
        }

        @DisplayName("비밀번호가 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNull() {
            // arrange
            String value = null;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호가 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsEmpty() {
            // arrange
            String value = "";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호가 8자 미만이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooShort() {
            // arrange
            String value = "abc12!@";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호가 16자를 초과하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooLong() {
            // arrange
            String value = "abcdefgh1234!@#$%";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 특수문자가 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenSpecialCharacterIsMissing() {
            // arrange
            String value = "abcd1234";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 숫자가 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenDigitIsMissing() {
            // arrange
            String value = "abcd!@#$";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 소문자가 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenLowercaseIsMissing() {
            // arrange
            String value = "1234!@#$";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 대문자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenUppercaseIsIncluded() {
            // arrange
            String value = "ABCD12!@";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 공백이 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsWhitespace() {
            // arrange
            String value = "abcd12 !";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("비밀번호에 허용되지 않은 특수문자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenDisallowedSpecialCharacterIsIncluded() {
            // arrange
            String value = "abcd12!?";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Password(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }
}

package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginIdTest {
    @DisplayName("LoginId를 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("유효한 형식의 ID가 주어지면, 정상적으로 생성된다.")
        @Test
        void createsLoginId_whenValidIdIsProvided() {
            // arrange
            String value = "user01";

            // act
            LoginId loginId = new LoginId(value);

            // assert
            assertThat(loginId.getValue()).isEqualTo(value);
        }

        @DisplayName("ID가 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNull() {
            // arrange
            String value = null;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID가 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsEmpty() {
            // arrange
            String value = "";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID가 4자 미만이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooShort() {
            // arrange
            String value = "abc";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID가 10자를 초과하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooLong() {
            // arrange
            String value = "abcdefghijk";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID에 대문자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsUppercase() {
            // arrange
            String value = "User01";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID에 한글이 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsKorean() {
            // arrange
            String value = "홍길동";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID에 특수문자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsSpecialCharacter() {
            // arrange
            String value = "user@1";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("ID에 공백이 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsWhitespace() {
            // arrange
            String value = "user 01";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new LoginId(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }
}

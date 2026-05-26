package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmailTest {
    @DisplayName("Email을 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("유효한 형식의 이메일이 주어지면, 정상적으로 생성된다.")
        @Test
        void createsEmail_whenValidEmailIsProvided() {
            // arrange
            String value = "john@example.com";

            // act
            Email email = new Email(value);

            // assert
            assertThat(email.getValue()).isEqualTo(value);
        }

        @DisplayName("대문자가 포함된 이메일이 주어지면, 소문자로 정규화되어 생성된다.")
        @Test
        void createsEmail_normalizedToLowercase_whenUppercaseIsProvided() {
            // arrange
            String value = "John@Example.COM";

            // act
            Email email = new Email(value);

            // assert
            assertThat(email.getValue()).isEqualTo("john@example.com");
        }

        @DisplayName("점, 플러스, 서브도메인이 포함된 이메일이 주어지면, 정상적으로 생성된다.")
        @Test
        void createsEmail_whenSpecialFormatIsProvided() {
            // arrange
            String value = "user.name+tag@example.co.kr";

            // act
            Email email = new Email(value);

            // assert
            assertThat(email.getValue()).isEqualTo(value);
        }

        @DisplayName("이메일이 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNull() {
            // arrange
            String value = null;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일이 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsEmpty() {
            // arrange
            String value = "";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일에 @가 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenAtSignIsMissing() {
            // arrange
            String value = "johnexample.com";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일의 도메인에 점이 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenDomainHasNoDot() {
            // arrange
            String value = "john@example";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일에 로컬 파트가 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenLocalPartIsMissing() {
            // arrange
            String value = "@example.com";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일에 도메인이 없으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenDomainIsMissing() {
            // arrange
            String value = "john@";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일의 TLD가 1자이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenTldIsTooShort() {
            // arrange
            String value = "john@example.c";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일에 공백이 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsWhitespace() {
            // arrange
            String value = "john @example.com";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이메일이 254자를 초과하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooLong() {
            // arrange
            String value = "a".repeat(249) + "@e.com";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Email(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }
}

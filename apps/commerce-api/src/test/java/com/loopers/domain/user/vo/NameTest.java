package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NameTest {
    @DisplayName("Name을 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("한글 이름이 주어지면, 정상적으로 생성된다.")
        @Test
        void createsName_whenKoreanIsProvided() {
            // arrange
            String value = "홍길동";

            // act
            Name name = new Name(value);

            // assert
            assertThat(name.getValue()).isEqualTo(value);
        }

        @DisplayName("영문 이름이 주어지면, 정상적으로 생성된다.")
        @Test
        void createsName_whenEnglishIsProvided() {
            // arrange
            String value = "john";

            // act
            Name name = new Name(value);

            // assert
            assertThat(name.getValue()).isEqualTo(value);
        }

        @DisplayName("한글과 영문, 공백이 섞인 이름이 주어지면, 정상적으로 생성된다.")
        @Test
        void createsName_whenMixedWithSpaceIsProvided() {
            // arrange
            String value = "홍 john";

            // act
            Name name = new Name(value);

            // assert
            assertThat(name.getValue()).isEqualTo(value);
        }

        @DisplayName("앞뒤에 공백이 있는 이름이 주어지면, trim된 값으로 정상적으로 생성된다.")
        @Test
        void createsName_withTrimmedValue_whenSurroundedBySpaces() {
            // arrange
            String value = "  홍길동  ";

            // act
            Name name = new Name(value);

            // assert
            assertThat(name.getValue()).isEqualTo("홍길동");
        }

        @DisplayName("이름이 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNull() {
            // arrange
            String value = null;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름이 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsEmpty() {
            // arrange
            String value = "";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름이 공백으로만 이루어져 있으면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsBlank() {
            // arrange
            String value = "   ";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름이 trim 후 2자 미만이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooShort() {
            // arrange
            String value = "홍";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름이 trim 후 10자를 초과하면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsTooLong() {
            // arrange
            String value = "홍길동홍길동홍길동홍김";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름에 숫자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsDigit() {
            // arrange
            String value = "홍길동1";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름에 특수문자가 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsSpecialCharacter() {
            // arrange
            String value = "홍길동!";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("이름에 연속된 공백이 포함되면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueContainsConsecutiveSpaces() {
            // arrange
            String value = "홍  길동";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new Name(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }
}

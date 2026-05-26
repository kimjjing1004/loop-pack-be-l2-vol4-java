package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BirthDateTest {
    @DisplayName("BirthDate를 생성할 때, ")
    @Nested
    class Create {
        @DisplayName("유효한 yyyy-MM-dd 형식의 과거 날짜가 주어지면, 정상적으로 생성된다.")
        @Test
        void createsBirthDate_whenValidPastDateIsProvided() {
            // arrange
            String value = "1990-05-15";

            // act
            BirthDate birthDate = new BirthDate(value);

            // assert
            assertThat(birthDate.getValue()).isEqualTo(LocalDate.of(1990, 5, 15));
        }

        @DisplayName("오늘 날짜가 주어지면, 정상적으로 생성된다.")
        @Test
        void createsBirthDate_whenTodayIsProvided() {
            // arrange
            LocalDate today = LocalDate.now();
            String value = today.format(DateTimeFormatter.ISO_LOCAL_DATE);

            // act
            BirthDate birthDate = new BirthDate(value);

            // assert
            assertThat(birthDate.getValue()).isEqualTo(today);
        }

        @DisplayName("생년월일이 null이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNull() {
            // arrange
            String value = null;

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("생년월일이 빈 문자열이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsEmpty() {
            // arrange
            String value = "";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("생년월일이 슬래시 구분자 형식이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueUsesSlashFormat() {
            // arrange
            String value = "1990/05/15";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("생년월일이 yyyyMMdd 8자리 형식이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsCompactFormat() {
            // arrange
            String value = "19900515";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("존재하지 않는 날짜(2025-02-30)이면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenDateDoesNotExist() {
            // arrange
            String value = "2025-02-30";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("잘못된 월(13월)이 주어지면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenMonthIsInvalid() {
            // arrange
            String value = "2025-13-01";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("미래 날짜가 주어지면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenFutureDateIsProvided() {
            // arrange
            LocalDate tomorrow = LocalDate.now().plusDays(1);
            String value = tomorrow.format(DateTimeFormatter.ISO_LOCAL_DATE);

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }

        @DisplayName("날짜가 아닌 문자열이 주어지면, BAD_REQUEST 예외가 발생한다.")
        @Test
        void throwsBadRequestException_whenValueIsNotDate() {
            // arrange
            String value = "abcdefghij";

            // act
            CoreException result = assertThrows(CoreException.class, () -> {
                new BirthDate(value);
            });

            // assert
            assertThat(result.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
        }
    }
}

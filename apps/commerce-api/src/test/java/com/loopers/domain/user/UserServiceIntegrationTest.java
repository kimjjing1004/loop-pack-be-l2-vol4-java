package com.loopers.domain.user;

import com.loopers.domain.user.vo.BirthDate;
import com.loopers.domain.user.vo.Email;
import com.loopers.domain.user.vo.LoginId;
import com.loopers.domain.user.vo.Name;
import com.loopers.domain.user.vo.Password;
import com.loopers.utils.DatabaseCleanUp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private DatabaseCleanUp databaseCleanUp;

    @AfterEach
    void tearDown() {
        databaseCleanUp.truncateAllTables();
    }

    private static UserModel createValidUser(String loginIdValue) {
        return new UserModel(
            new LoginId(loginIdValue),
            new Password("abcd12!@"),
            new Name("홍길동"),
            new BirthDate("1990-05-15"),
            new Email(loginIdValue + "@example.com"),
            Gender.MALE,
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
        );
    }

    @DisplayName("findByLoginId 호출 시, ")
    @Nested
    class FindByLoginId {
        @DisplayName("해당 ID 의 회원이 존재할 경우, 회원 정보가 반환된다.")
        @Test
        void returnsUserModel_whenUserExists() {
            // arrange
            UserModel saved = userService.save(createValidUser("user01"));

            // act
            Optional<UserModel> result = userService.findByLoginId(new LoginId("user01"));

            // assert
            assertAll(
                () -> assertThat(result).isPresent(),
                () -> assertThat(result.get().getId()).isEqualTo(saved.getId()),
                () -> assertThat(result.get().getLoginId().getValue()).isEqualTo("user01")
            );
        }

        @DisplayName("해당 ID 의 회원이 존재하지 않을 경우, Optional.empty가 반환된다.")
        @Test
        void returnsEmpty_whenUserDoesNotExist() {
            // arrange
            LoginId loginId = new LoginId("ghost1");

            // act
            Optional<UserModel> result = userService.findByLoginId(loginId);

            // assert
            assertThat(result).isEmpty();
        }
    }

    @DisplayName("existsByLoginId 호출 시, ")
    @Nested
    class ExistsByLoginId {
        @DisplayName("해당 ID 의 회원이 존재하면 true, 존재하지 않으면 false 가 반환된다.")
        @Test
        void returnsTrueIfExistsAndFalseOtherwise() {
            // arrange
            userService.save(createValidUser("user01"));

            // act
            boolean existing = userService.existsByLoginId(new LoginId("user01"));
            boolean nonExisting = userService.existsByLoginId(new LoginId("ghost1"));

            // assert
            assertAll(
                () -> assertThat(existing).isTrue(),
                () -> assertThat(nonExisting).isFalse()
            );
        }
    }
}

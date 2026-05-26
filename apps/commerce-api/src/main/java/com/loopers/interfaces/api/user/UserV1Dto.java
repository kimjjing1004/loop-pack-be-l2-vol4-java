package com.loopers.interfaces.api.user;

import com.loopers.application.user.UserCommand;
import com.loopers.application.user.UserInfo;
import com.loopers.domain.user.Gender;

import java.time.LocalDate;

public class UserV1Dto {

    public record SignupRequest(
        String loginId,
        String password,
        String name,
        String birthDate,
        String email,
        Gender gender
    ) {
        public UserCommand.Signup toCommand() {
            return new UserCommand.Signup(loginId, password, name, birthDate, email, gender);
        }
    }

    public record ChangePasswordRequest(
        String newPassword
    ) {
        public UserCommand.ChangePassword toCommand(String loginId, String currentPassword) {
            return new UserCommand.ChangePassword(loginId, currentPassword, newPassword);
        }
    }

    public record UserResponse(
        Long id,
        String loginId,
        String name,
        LocalDate birthDate,
        String email,
        Gender gender
    ) {
        public static UserResponse from(UserInfo info) {
            return new UserResponse(
                info.id(),
                info.loginId(),
                info.name(),
                info.birthDate(),
                info.email(),
                info.gender()
            );
        }
    }
}

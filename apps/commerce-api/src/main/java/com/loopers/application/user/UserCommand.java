package com.loopers.application.user;

import com.loopers.domain.user.Gender;
import com.loopers.domain.user.vo.BirthDate;
import com.loopers.domain.user.vo.Email;
import com.loopers.domain.user.vo.LoginId;
import com.loopers.domain.user.vo.Name;
import com.loopers.domain.user.vo.Password;

public class UserCommand {

    public record Signup(
        String loginId,
        String password,
        String name,
        String birthDate,
        String email,
        Gender gender
    ) {
        public LoginId toLoginId() {
            return new LoginId(loginId);
        }

        public Password toPassword() {
            return new Password(password);
        }

        public Name toName() {
            return new Name(name);
        }

        public BirthDate toBirthDate() {
            return new BirthDate(birthDate);
        }

        public Email toEmail() {
            return new Email(email);
        }
    }

    public record ChangePassword(
        String loginId,
        String currentPassword,
        String newPassword
    ) {
        public LoginId toLoginId() {
            return new LoginId(loginId);
        }

        public Password toNewPassword() {
            return new Password(newPassword);
        }
    }

    public record Authenticate(
        String loginId,
        String password
    ) {
        public LoginId toLoginId() {
            return new LoginId(loginId);
        }
    }
}

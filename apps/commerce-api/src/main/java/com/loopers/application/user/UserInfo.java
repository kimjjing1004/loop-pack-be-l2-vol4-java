package com.loopers.application.user;

import com.loopers.domain.user.Gender;
import com.loopers.domain.user.UserModel;

import java.time.LocalDate;

public record UserInfo(
    Long id,
    String loginId,
    String name,
    LocalDate birthDate,
    String email,
    Gender gender
) {
    public static UserInfo from(UserModel user) {
        return new UserInfo(
            user.getId(),
            user.getLoginId().getValue(),
            user.getName().getValue(),
            user.getBirthDate().getValue(),
            user.getEmail().getValue(),
            user.getGender()
        );
    }
}

package com.loopers.domain.user;

import com.loopers.domain.BaseEntity;
import com.loopers.domain.user.vo.BirthDate;
import com.loopers.domain.user.vo.Email;
import com.loopers.domain.user.vo.LoginId;
import com.loopers.domain.user.vo.Name;
import com.loopers.domain.user.vo.Password;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.format.DateTimeFormatter;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserModel extends BaseEntity {

    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Embedded
    private LoginId loginId;

    @Embedded
    private Name name;

    @Embedded
    private BirthDate birthDate;

    @Embedded
    private Email email;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10, nullable = false)
    private Gender gender;

    @Column(name = "password_hash", length = 60, nullable = false)
    private String passwordHash;

    public UserModel(LoginId loginId, Password password, Name name, BirthDate birthDate, Email email, Gender gender, String passwordHash) {
        if (gender == null) {
            throw new CoreException(ErrorType.BAD_REQUEST, "성별은 필수입니다.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "passwordHash는 필수입니다.");
        }
        validatePasswordNotContainingBirthDate(password, birthDate);

        this.loginId = loginId;
        this.name = name;
        this.birthDate = birthDate;
        this.email = email;
        this.gender = gender;
        this.passwordHash = passwordHash;
    }

    public void changePassword(Password newPassword, String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "passwordHash는 필수입니다.");
        }
        validatePasswordNotContainingBirthDate(newPassword, this.birthDate);
        this.passwordHash = newPasswordHash;
    }

    private static void validatePasswordNotContainingBirthDate(Password password, BirthDate birthDate) {
        String birthDateStr = birthDate.getValue().format(YYYYMMDD);
        if (password.getValue().contains(birthDateStr)) {
            throw new CoreException(ErrorType.BAD_REQUEST, "비밀번호는 생년월일을 포함할 수 없습니다.");
        }
    }
}

package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@Getter
@EqualsAndHashCode
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginId {

    private static final Pattern PATTERN = Pattern.compile("^[a-z0-9]{4,10}$");

    @Column(name = "login_id", length = 10, nullable = false, unique = true)
    private String value;

    public LoginId(String value) {
        if (value == null || value.isBlank()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "ID는 필수입니다.");
        }
        if (value.length() < 4 || value.length() > 10) {
            throw new CoreException(ErrorType.BAD_REQUEST, "ID는 4~10자여야 합니다.");
        }
        if (!PATTERN.matcher(value).matches()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "ID는 영문 소문자와 숫자만 사용할 수 있습니다.");
        }
        this.value = value;
    }
}

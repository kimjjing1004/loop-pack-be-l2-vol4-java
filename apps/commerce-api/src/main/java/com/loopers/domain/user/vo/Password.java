package com.loopers.domain.user.vo;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.regex.Pattern;

@Getter
@EqualsAndHashCode
public class Password {

    private static final Pattern ALLOWED_CHARS = Pattern.compile("^[a-z0-9!@#$%^&*]+$");
    private static final Pattern HAS_LOWERCASE = Pattern.compile(".*[a-z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");
    private static final Pattern HAS_SPECIAL = Pattern.compile(".*[!@#$%^&*].*");

    private final String value;

    public Password(String value) {
        if (value == null || value.isBlank()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "비밀번호는 필수입니다.");
        }
        if (value.length() < 8 || value.length() > 16) {
            throw new CoreException(ErrorType.BAD_REQUEST, "비밀번호는 8~16자여야 합니다.");
        }
        if (!ALLOWED_CHARS.matcher(value).matches()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "비밀번호는 영문 소문자, 숫자, 특수문자(!@#$%^&*)만 사용할 수 있습니다.");
        }
        if (!HAS_LOWERCASE.matcher(value).matches()
            || !HAS_DIGIT.matcher(value).matches()
            || !HAS_SPECIAL.matcher(value).matches()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "비밀번호는 영문 소문자, 숫자, 특수문자(!@#$%^&*)를 모두 포함해야 합니다.");
        }
        this.value = value;
    }
}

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
public class Name {

    private static final Pattern PATTERN = Pattern.compile("^[가-힣a-zA-Z ]+$");

    @Column(name = "name", length = 10, nullable = false)
    private String value;

    public Name(String value) {
        if (value == null || value.isBlank()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "이름은 필수입니다.");
        }
        String trimmed = value.trim();
        if (trimmed.length() < 2 || trimmed.length() > 10) {
            throw new CoreException(ErrorType.BAD_REQUEST, "이름은 2~10자여야 합니다.");
        }
        if (!PATTERN.matcher(trimmed).matches()) {
            throw new CoreException(ErrorType.BAD_REQUEST, "이름은 한글과 영문만 사용할 수 있습니다.");
        }
        if (trimmed.contains("  ")) {
            throw new CoreException(ErrorType.BAD_REQUEST, "이름에 연속된 공백을 사용할 수 없습니다.");
        }
        this.value = trimmed;
    }
}

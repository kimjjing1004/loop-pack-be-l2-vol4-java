package com.loopers.application.user;

import com.loopers.domain.user.UserModel;
import com.loopers.domain.user.UserService;
import com.loopers.domain.user.vo.LoginId;
import com.loopers.domain.user.vo.Password;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class UserFacade {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserInfo signup(UserCommand.Signup command) {
        LoginId loginId = command.toLoginId();
        if (userService.existsByLoginId(loginId)) {
            throw new CoreException(ErrorType.CONFLICT, "이미 사용중인 ID 입니다.");
        }

        Password password = command.toPassword();
        String passwordHash = passwordEncoder.encode(password.getValue());

        UserModel user = new UserModel(
            loginId,
            password,
            command.toName(),
            command.toBirthDate(),
            command.toEmail(),
            command.gender(),
            passwordHash
        );

        UserModel saved = userService.save(user);
        return UserInfo.from(saved);
    }

    @Transactional(readOnly = true)
    public UserInfo getMyInfo(UserCommand.Authenticate command) {
        UserModel user = authenticate(command);
        return UserInfo.from(user);
    }

    @Transactional
    public UserInfo changePassword(UserCommand.ChangePassword command) {
        UserModel user = authenticate(new UserCommand.Authenticate(command.loginId(), command.currentPassword()));

        Password newPassword = command.toNewPassword();
        String newHash = passwordEncoder.encode(newPassword.getValue());
        user.changePassword(newPassword, newHash);

        return UserInfo.from(user);
    }

    private UserModel authenticate(UserCommand.Authenticate command) {
        UserModel user = userService.findByLoginId(command.toLoginId())
            .orElseThrow(() -> new CoreException(ErrorType.NOT_FOUND, "존재하지 않는 사용자입니다."));
        if (!passwordEncoder.matches(command.password(), user.getPasswordHash())) {
            throw new CoreException(ErrorType.UNAUTHORIZED, "비밀번호가 올바르지 않습니다.");
        }
        return user;
    }
}

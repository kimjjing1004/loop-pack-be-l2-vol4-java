package com.loopers.domain.user;

import com.loopers.domain.user.vo.LoginId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserModel save(UserModel user) {
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Optional<UserModel> findByLoginId(LoginId loginId) {
        return userRepository.findByLoginId(loginId);
    }

    @Transactional(readOnly = true)
    public boolean existsByLoginId(LoginId loginId) {
        return userRepository.existsByLoginId(loginId);
    }
}

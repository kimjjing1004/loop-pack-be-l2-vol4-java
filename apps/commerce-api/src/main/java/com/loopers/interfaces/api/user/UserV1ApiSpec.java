package com.loopers.interfaces.api.user;

import com.loopers.interfaces.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "User V1 API", description = "회원 관련 API 입니다.")
public interface UserV1ApiSpec {

    @Operation(summary = "회원가입", description = "신규 회원을 등록합니다.")
    ApiResponse<UserV1Dto.UserResponse> signup(UserV1Dto.SignupRequest request);

    @Operation(summary = "내 정보 조회", description = "인증된 사용자의 정보를 조회합니다.")
    ApiResponse<UserV1Dto.UserResponse> getMyInfo(
        @Parameter(description = "로그인 ID", required = true) String loginId,
        @Parameter(description = "로그인 비밀번호", required = true) String loginPassword
    );

    @Operation(summary = "비밀번호 수정", description = "인증된 사용자의 비밀번호를 변경합니다.")
    ApiResponse<UserV1Dto.UserResponse> changePassword(
        @Parameter(description = "로그인 ID", required = true) String loginId,
        @Parameter(description = "로그인 비밀번호", required = true) String loginPassword,
        UserV1Dto.ChangePasswordRequest request
    );
}

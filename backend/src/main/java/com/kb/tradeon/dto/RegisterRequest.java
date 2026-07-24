package com.kb.tradeon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "username은 필수입니다.")
        @Size(min = 3, max = 40, message = "username은 3~40자로 입력해야 합니다.")
        String username,

        @NotBlank(message = "password는 필수입니다.")
        @Size(min = 4, max = 80, message = "password는 4~80자로 입력해야 합니다.")
        String password,

        @NotBlank(message = "displayName은 필수입니다.")
        @Size(max = 80, message = "displayName은 80자 이하로 입력해야 합니다.")
        String displayName
) {
}

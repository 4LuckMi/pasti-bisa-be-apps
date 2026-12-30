package com.pasti_bisa.backend.modules.identity.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.pasti_bisa.backend.modules.identity.domain.PasswordRules;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(min = 2, max = 120) String displayName,
        @NotBlank @Size(min = PasswordRules.MINIMUM_LENGTH, max = 72) String password) {
    @Override public String toString() { return "RegisterRequest[credentials=REDACTED]"; }
}

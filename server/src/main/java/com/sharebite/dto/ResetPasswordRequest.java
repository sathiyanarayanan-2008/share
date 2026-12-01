package com.sharebite.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResetPasswordRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    @NotBlank(message = "Reset code or recovery key is required")
    private String resetCodeOrRecoveryKey;

    @NotBlank(message = "New password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String newPassword;

    public ResetPasswordRequest() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getResetCodeOrRecoveryKey() {
        return resetCodeOrRecoveryKey;
    }

    public void setResetCodeOrRecoveryKey(String resetCodeOrRecoveryKey) {
        this.resetCodeOrRecoveryKey = resetCodeOrRecoveryKey;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}

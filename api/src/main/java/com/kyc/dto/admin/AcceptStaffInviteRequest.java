package com.kyc.dto.admin;

import com.kyc.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptStaffInviteRequest(@NotBlank @Size(max = 256) String token, @StrongPassword String password) {}

package com.kyc.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StaffRoleRequest(@NotBlank @Size(max = 32) String role) {}

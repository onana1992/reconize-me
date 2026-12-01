package com.kyc.security;

import java.util.UUID;

public record StaffPrincipal(UUID id, String email, String role) {}

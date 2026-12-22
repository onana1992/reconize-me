package com.kyc.dto.console;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TwoFactorCodeRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}

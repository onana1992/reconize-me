package com.kyc.dto.account;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TwoFactorLoginRequest(
        @NotBlank @JsonProperty("challenge_token") String challengeToken,
        @NotBlank @Pattern(regexp = "\\d{6}") String code) {}

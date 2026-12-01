package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StaffAdjustmentRequest(String direction, @JsonProperty("amount_minor") Long amountMinor, String reason) {}

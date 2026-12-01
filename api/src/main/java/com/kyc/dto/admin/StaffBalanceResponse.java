package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StaffBalanceResponse(@JsonProperty("balance_minor") long balanceMinor) {}

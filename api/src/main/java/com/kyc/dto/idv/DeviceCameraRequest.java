package com.kyc.dto.idv;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DeviceCameraRequest(List<String> labels) {}
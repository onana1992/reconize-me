package com.kyc.dto.idv;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DeviceSheetRequest(
        String browser,
        @JsonProperty("browser_version") String browserVersion,
        String os,
        String language,
        String timezone,
        @JsonProperty("screen_width") Integer screenWidth,
        @JsonProperty("screen_height") Integer screenHeight,
        @JsonProperty("pixel_ratio") Double pixelRatio,
        Boolean touch,
        @JsonProperty("hardware_concurrency") Integer hardwareConcurrency,
        @JsonProperty("device_memory_gb") Integer deviceMemoryGb,
        @JsonProperty("webgl_renderer") String webglRenderer,
        @JsonProperty("camera_count") Integer cameraCount,
        Boolean webdriver,
        Boolean headless,
        @JsonProperty("installation_id") String installationId) {}

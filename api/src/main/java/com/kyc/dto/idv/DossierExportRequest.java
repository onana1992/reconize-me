package com.kyc.dto.idv;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.UUID;

public record DossierExportRequest(String scope, @JsonProperty("ids") List<UUID> ids) {}

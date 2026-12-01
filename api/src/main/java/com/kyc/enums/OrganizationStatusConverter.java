package com.kyc.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class OrganizationStatusConverter implements AttributeConverter<OrganizationStatus, String> {

    @Override
    public String convertToDatabaseColumn(OrganizationStatus attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public OrganizationStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : OrganizationStatus.parse(dbData);
    }
}

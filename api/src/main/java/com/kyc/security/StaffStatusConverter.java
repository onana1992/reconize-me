package com.kyc.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class StaffStatusConverter implements AttributeConverter<StaffStatus, String> {

    @Override
    public String convertToDatabaseColumn(StaffStatus attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public StaffStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : StaffStatus.parse(dbData);
    }
}

package com.kyc.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class StaffRoleConverter implements AttributeConverter<StaffRole, String> {

    @Override
    public String convertToDatabaseColumn(StaffRole attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public StaffRole convertToEntityAttribute(String dbData) {
        return dbData == null ? null : StaffRole.parse(dbData);
    }
}

package com.dch.tutorial.thymeleaf.common.dataaccess;

import com.dch.tutorial.thymeleaf.enums.DataStatus;

import jakarta.persistence.AttributeConverter;

/**
 * Class that used to convert entity attribute state into database column
 * representation and back again.
 *
 * @author David.Christianto
 */
public class DataStatusConverter implements AttributeConverter<DataStatus, Integer> {

    @Override
    public Integer convertToDatabaseColumn(DataStatus dataStatus) {
        return dataStatus == null ? null : dataStatus.getCode();
    }

    @Override
    public DataStatus convertToEntityAttribute(Integer dbData) {
        if (dbData == null)
            return null;

        return switch (dbData) {
            case 0 -> DataStatus.ACTIVATED;
            case 1 -> DataStatus.DELETED;
            default -> null;
        };
    }
}

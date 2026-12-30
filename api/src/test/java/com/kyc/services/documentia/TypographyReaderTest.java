package com.kyc.services.documentia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.documentia.ParsedDocument.ExtractedField;
import com.kyc.dto.documentia.Typography;
import com.kyc.dto.documentia.Typography.ValueCheck;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TypographyReaderTest {

    private static final List<ExtractedField> FIELDS = List.of(
            field("lastName", "ONANA ONDOA"),
            field("firstName", "MARIE"),
            field("sex", "F"),
            field("mrz", "P<CMRONANA<<MARIE"));

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void oneDifferentWordLowersTheWholeFace() {
        Typography typography = read("""
                { "values": [
                  { "field": "firstName", "status": "coherent" },
                  { "field": "lastName", "status": "incoherent", "severity": "strong", "word": 2, "deviation": "different_font" }
                ] }
                """);

        assertEquals(0.0, typography.valuesScore());
        assertEquals(
                new ValueCheck("lastName", "incoherent", "strong", 2, "different_font"), typography.values().get(1));
        assertNull(typography.labels());
        assertNull(typography.labelsScore());
        assertTrue(typography.deviation());
    }

    @Test
    void slightOrUnknownSeverityCountsHalf() {
        Typography slight = read("""
                { "values": [ { "field": "lastName", "status": "incoherent", "severity": "slight" } ] }
                """);
        assertEquals(0.5, slight.valuesScore());
        assertTrue(slight.deviation());
        assertEquals(0.5, read("""
                { "values": [ { "field": "lastName", "status": "incoherent", "severity": "certain" } ] }
                """).valuesScore());
    }

    @Test
    void unmeasuredIsNotAZero() {
        Typography typography = read("""
                { "labels": { "status": "unmeasured", "measured": 0 },
                  "values": [ { "field": "lastName", "status": "unmeasured" } ] }
                """);

        assertNull(typography.labelsScore());
        assertNull(typography.valuesScore());
        assertEquals("unmeasured", typography.values().get(0).status());
        assertFalse(typography.deviation());
    }

    @Test
    void singleCharacterCannotBeIncoherent() {
        Typography typography = read("""
                { "values": [ { "field": "sex", "status": "incoherent", "severity": "strong" } ] }
                """);

        assertEquals("not_applicable", typography.values().get(0).status());
        assertNull(typography.valuesScore());
        assertFalse(typography.deviation());
    }

    @Test
    void ignoresMrzUnknownFieldsAndRepeats() {
        Typography typography = read("""
                { "values": [
                  { "field": "mrz", "status": "incoherent", "severity": "strong" },
                  { "field": "notRead", "status": "incoherent", "severity": "strong" },
                  { "field": "lastName", "status": "coherent" },
                  { "field": "lastName", "status": "incoherent", "severity": "strong" },
                  { "field": "firstName", "status": "FORGED" },
                  "texte"
                ] }
                """);

        assertEquals(List.of(new ValueCheck("lastName", "coherent", null, null, null)), typography.values());
        assertEquals(1.0, typography.valuesScore());
    }

    @Test
    void labelPenaltyIsSharedByTheMeasuredLabels() {
        Typography typography = read("""
                { "labels": { "status": "incoherent", "measured": 8, "deviations": [
                  { "label": "Sexe", "severity": "strong", "deviation": "different_font" },
                  { "label": "Taille", "severity": "slight", "deviation": "different_size" }
                ] } }
                """);

        assertEquals(0.8125, typography.labelsScore());
        assertEquals("incoherent", typography.labels().status());
        assertTrue(typography.values().isEmpty());
        assertTrue(typography.deviation());
    }

    @Test
    void boldBetweenLabelsIsNormal() {
        Typography typography = read("""
                { "labels": { "status": "incoherent", "measured": 8, "deviations": [
                  { "label": "Sexe", "severity": "strong", "deviation": "different_weight" }
                ] } }
                """);

        assertEquals("coherent", typography.labels().status());
        assertEquals(1.0, typography.labelsScore());
    }

    @Test
    void labelDeviationWithoutDetailIsNotAMeasure() {
        Typography typography = read("""
                { "labels": { "status": "incoherent", "measured": 8, "deviations": [] } }
                """);

        assertEquals("unmeasured", typography.labels().status());
        assertNull(typography.labelsScore());
    }

    @Test
    void singleLabelHasNoScore() {
        assertNull(read("""
                { "labels": { "status": "coherent", "measured": 1, "deviations": [] } }
                """).labelsScore());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "null", "[]", "\"coherent\"", "12", "{}",
        "{\"labels\":[],\"values\":{}}",
        "{\"labels\":{\"status\":4},\"values\":[null,3,{\"field\":7}]}"
    })
    void malformedBlockIsAbsent(String json) {
        assertNull(read(json));
    }

    @Test
    void missingBlockIsAbsent() {
        assertNull(TypographyReader.read(null, FIELDS));
    }

    private Typography read(String json) {
        try {
            return TypographyReader.read(mapper.readTree(json), FIELDS);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static ExtractedField field(String name, String value) {
        return new ExtractedField(name, value, 0.95, "VISUAL_TEXT");
    }
}

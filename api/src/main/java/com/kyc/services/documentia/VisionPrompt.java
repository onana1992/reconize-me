package com.kyc.services.documentia;

import com.kyc.dto.documentia.DocumentIaCatalogResponse.FieldPrompt;
import com.kyc.dto.documentia.DocumentIaCatalogResponse.Schema;
import java.util.List;

public final class VisionPrompt {

    private VisionPrompt() {}

    public static String fromCatalog(List<Schema> schemas) {
        return fromCatalog(schemas, null);
    }

    public static String fromCatalog(List<Schema> schemas, String captureSide) {
        StringBuilder prompt = new StringBuilder();
        prompt.append(
                "Return one JSON document matching the response schema. First decide whether the image is one of the documents below. Each entry is one side of one document. Assign its code only when the printed title and issuer are those of that entry. Do not choose the nearest entry. A name, a date, or a plastic card is not enough. A hospital card, a university card, a health card, or any other card is not a catalog document: set classification.code to UNKNOWN, classification.confidence to 0, and fields to an empty array. classification.side is FRONT or BACK for a catalog document, and UNKNOWN otherwise. classification.version is only the version token, such as 2024. Do not copy country, document type, side, or jurisdiction into version. For lastName and firstName, read the printed zone and copy every printed word of that field, in order, including a repeated word. Do not drop a word, and do not shorten the printed name to match the MRZ. Field names must be copied from the list of the chosen side:\n");
        if (schemas != null) {
            for (Schema schema : schemas) {
                if (!otherSide(captureSide, schema)) {
                    appendFull(prompt, schema);
                }
            }
        }
        if (captureSide != null && !captureSide.isBlank()) {
            prompt.append("\nCapture side: ").append(captureSide.trim()).append('\n');
            prompt.append(
                    "The applicant was asked for this side. Set classification.side to the side you actually see, even when it differs. If it is not this side, report that side and return an empty fields array.\n");
        }
        return prompt.toString();
    }

    /** Champs déjà lus. Le modèle juge le style, sans recopier les valeurs. */
    public static String typography(List<String> fields, String captureSide) {
        StringBuilder prompt = new StringBuilder();
        prompt.append(
                "Judge only the typography of this document image. Do not read or return field values. Reply with one JSON object: {\"typography\":{\"labels\":{\"status\":\"coherent\",\"measured\":0,\"deviations\":[]},\"values\":[]}}.\n");
        if (captureSide != null && !captureSide.isBlank()) {
            prompt.append("Capture side: ").append(captureSide.trim()).append('\n');
        }
        prompt.append("Fields to judge:\n");
        if (fields != null) {
            for (String field : fields) {
                if (field == null || field.isBlank() || "mrz".equals(field) || "barcode".equals(field)) {
                    continue;
                }
                prompt.append("- ").append(field.trim()).append('\n');
            }
        }
        return prompt.toString();
    }

    /** Le verso sans MRZ tient dans une vignette. Une MRZ garde le détail haut. */
    public static String imageDetail(String captureSide, List<Schema> schemas) {
        if (captureSide == null || !"BACK".equalsIgnoreCase(captureSide.trim())) {
            return "high";
        }
        if (schemas != null) {
            for (Schema schema : schemas) {
                if (schema.side() != null
                        && captureSide.trim().equalsIgnoreCase(schema.side())
                        && hasMrz(schema)) {
                    return "high";
                }
            }
        }
        return "low";
    }

    private static boolean otherSide(String captureSide, Schema schema) {
        return captureSide != null
                && !captureSide.isBlank()
                && schema.side() != null
                && !captureSide.trim().equalsIgnoreCase(schema.side());
    }

    private static void appendFull(StringBuilder prompt, Schema schema) {
        prompt.append("code: ").append(schema.code()).append('\n');
        prompt.append("side: ").append(schema.side()).append('\n');
        prompt.append("version: ").append(schema.version()).append('\n');
        if (schema.marks() != null) {
            boolean any = false;
            for (String mark : schema.marks()) {
                if (mark == null || mark.isBlank()) {
                    continue;
                }
                if (!any) {
                    prompt.append("marks:\n");
                    any = true;
                }
                prompt.append("  ").append(mark.trim()).append('\n');
            }
        }
        if (schema.reading() != null && !schema.reading().isBlank()) {
            prompt.append("reading: ").append(schema.reading().trim()).append('\n');
        }
        if (schema.fields() == null || schema.fields().isEmpty()) {
            return;
        }
        StringBuilder names = new StringBuilder();
        StringBuilder hints = new StringBuilder();
        for (FieldPrompt field : schema.fields()) {
            if (field.name() == null || field.name().isBlank()) {
                continue;
            }
            if (!names.isEmpty()) {
                names.append(", ");
            }
            names.append(field.name());
            if (field.hint() != null && !field.hint().isBlank()) {
                hints.append("  ").append(field.name()).append(": ").append(field.hint().trim()).append('\n');
            }
        }
        if (!names.isEmpty()) {
            prompt.append("fields: ").append(names).append('\n');
        }
        if (!hints.isEmpty()) {
            prompt.append("hints:\n").append(hints);
        }
    }

    private static boolean hasMrz(Schema schema) {
        if (schema.fields() == null) {
            return false;
        }
        for (FieldPrompt field : schema.fields()) {
            if ("mrz".equals(field.name())) {
                return true;
            }
        }
        return false;
    }

}

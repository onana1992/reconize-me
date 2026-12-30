package com.kyc.ports;

/**
 * Image plus catalogue actif vers le JSON brut du modèle.
 */
public interface VisionDocumentPort {

    String complete(byte[] image, String mediaType, String prompt);

    /** {@code low} envoie une seule vignette. {@code high} reste le défaut. */
    default String complete(byte[] image, String mediaType, String prompt, String detail) {
        return complete(image, mediaType, prompt);
    }

    /**
     * Lecture typographique seule. {@code null} signifie que ce fournisseur ne la sépare pas :
     * le bloc éventuellement présent dans la lecture d'identité suffit.
     */
    default String completeTypography(byte[] image, String mediaType, String prompt, String detail) {
        return null;
    }
}

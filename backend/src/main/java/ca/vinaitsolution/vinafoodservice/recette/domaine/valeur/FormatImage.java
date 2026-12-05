package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Formats d'image admis pour une photographie (ADR 0117), reconnus par leur nombre magique : l'en-tête {@code Content-Type} d'un
 * dépôt n'est jamais cru.
 */
public enum FormatImage {

    JPEG("image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
    PNG("image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

    private final String typeMedia;
    private final byte[] signature;

    FormatImage(String typeMedia, byte[] signature) {
        this.typeMedia = typeMedia;
        this.signature = signature;
    }

    public String typeMedia() {
        return typeMedia;
    }

    /** Format dont les premiers octets portent la signature ; vide pour tout autre contenu. */
    public static Optional<FormatImage> detecter(byte[] octets) {
        return Arrays.stream(values()).filter(format -> format.commencePar(octets)).findFirst();
    }

    /** Format d'un type média enregistré ; vide pour un type que la photothèque n'admet pas. */
    public static Optional<FormatImage> duTypeMedia(String typeMedia) {
        return Arrays.stream(values()).filter(format -> format.typeMedia.equals(typeMedia)).findFirst();
    }

    private boolean commencePar(byte[] octets) {
        return octets.length >= signature.length && Arrays.equals(octets, 0, signature.length, signature, 0, signature.length);
    }
}

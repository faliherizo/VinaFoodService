package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Format admis d'une photo de non-conformité (VF-91), reconnu par ses premiers octets, jamais par l'en-tête annoncé : JPEG ou PNG. */
public enum FormatPhoto {
    JPEG("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
    PNG("image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

    private final String typeMedia;
    private final byte[] signature;

    FormatPhoto(String typeMedia, byte[] signature) {
        this.typeMedia = typeMedia;
        this.signature = signature;
    }

    public String typeMedia() {
        return typeMedia;
    }

    public int longueurSignature() {
        return signature.length;
    }

    public static Optional<FormatPhoto> detecter(byte[] octets) {
        return Arrays.stream(values()).filter(format -> format.reconnait(octets)).findFirst();
    }

    /** Format d'un type de média enregistré ; un type inconnu est une erreur de données. */
    public static FormatPhoto parTypeMedia(String typeMedia) {
        return Arrays.stream(values()).filter(format -> format.typeMedia.equals(typeMedia)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Type de photo inconnu"));
    }

    private boolean reconnait(byte[] octets) {
        return octets.length >= signature.length && Arrays.equals(octets, 0, signature.length, signature, 0, signature.length);
    }
}

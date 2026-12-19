package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Format admis d'une pièce jointe de demande (VF-41, ADR 0169), reconnu par ses premiers octets — jamais par le nom ni par le type
 * annoncé : PDF, JPEG ou PNG.
 */
public enum FormatPieceJointe {
    PDF("application/pdf", new byte[] {'%', 'P', 'D', 'F', '-'}),
    JPEG("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
    PNG("image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

    private final String typeMedia;
    private final byte[] signature;

    FormatPieceJointe(String typeMedia, byte[] signature) {
        this.typeMedia = typeMedia;
        this.signature = signature;
    }

    public String typeMedia() {
        return typeMedia;
    }

    public static Optional<FormatPieceJointe> detecter(byte[] octets) {
        return Arrays.stream(values()).filter(format -> format.reconnait(octets)).findFirst();
    }

    public static Optional<FormatPieceJointe> parTypeMedia(String typeMedia) {
        return Arrays.stream(values()).filter(format -> format.typeMedia.equals(typeMedia)).findFirst();
    }

    private boolean reconnait(byte[] octets) {
        return octets.length >= signature.length && Arrays.equals(octets, 0, signature.length, signature, 0, signature.length);
    }
}

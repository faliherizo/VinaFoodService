package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

/**
 * Secret partagé TOTP d'une personne (RFC 6238) : 160 bits, la taille de sortie de HMAC-SHA-1 (RFC 4226 §4, ASVS V2.8.3). Chiffré au
 * repos ; en clair seulement le temps d'un calcul ou de l'enrôlement. Jamais dans un {@code toString()}.
 */
public final class SecretTotp {

    public static final int OCTETS = 20;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BITS_PAR_CARACTERE = 5;
    private static final int GROUPE = 4;

    private final byte[] octets;

    public SecretTotp(byte[] octets) {
        if (octets == null || octets.length != OCTETS) {
            throw new IllegalArgumentException("Un secret TOTP compte " + OCTETS + " octets");
        }
        this.octets = octets.clone();
    }

    /** À ne remettre qu'au calcul HMAC et au chiffrement. */
    public byte[] reveler() {
        return octets.clone();
    }

    /** Base32 (RFC 4648) sans remplissage : 32 caractères pour 160 bits, forme attendue par l'URL {@code otpauth}. */
    public String base32() {
        StringBuilder texte = new StringBuilder();
        int tampon = 0;
        int bits = 0;
        for (byte octet : octets) {
            tampon = (tampon << Byte.SIZE) | (octet & 0xFF);
            bits += Byte.SIZE;
            while (bits >= BITS_PAR_CARACTERE) {
                texte.append(ALPHABET.charAt((tampon >> (bits - BITS_PAR_CARACTERE)) & 0x1F));
                bits -= BITS_PAR_CARACTERE;
            }
        }
        return texte.toString();
    }

    /** Clé lisible pour la saisie manuelle (WCAG 1.1.1) : Base32 en groupes de 4 caractères. */
    public String cleLisible() {
        String base32 = base32();
        StringBuilder groupee = new StringBuilder();
        for (int rang = 0; rang < base32.length(); rang += GROUPE) {
            groupee.append(rang == 0 ? "" : " ").append(base32, rang, Math.min(rang + GROUPE, base32.length()));
        }
        return groupee.toString();
    }

    @Override
    public String toString() {
        return "SecretTotp[***]";
    }
}

package ca.vinaitsolution.vinafoodservice.recette.infrastructure.image;

/**
 * Orientation EXIF (étiquette 0x0112, valeurs 1 à 8) d'un JPEG : la seule information EXIF que le réencodage retient (ADR 0117),
 * pour qu'une photographie prise de côté s'affiche droite une fois ses métadonnées retirées. Lecture bornée et défensive : un
 * en-tête absent, tronqué ou incohérent donne 1 (« telle quelle »), jamais une erreur.
 */
public final class OrientationExif {

    public static final int NORMALE = 1;
    private static final int ETIQUETTE_ORIENTATION = 0x0112;
    private static final int MARQUEUR_APP1 = 0xE1;
    private static final int DEBUT_BALAYAGE = 0xDA;
    private static final byte[] EXIF = {'E', 'x', 'i', 'f', 0, 0};

    private OrientationExif() {
    }

    /** Orientation déclarée par le JPEG, de 1 à 8 ; 1 si elle est absente ou illisible. */
    public static int lire(byte[] jpeg) {
        int position = 2;
        while (position + 4 <= jpeg.length && octet(jpeg, position) == 0xFF) {
            int marqueur = octet(jpeg, position + 1);
            int longueur = entier16(jpeg, position + 2, false);
            if (marqueur == DEBUT_BALAYAGE || longueur < 2) {
                return NORMALE;
            }
            if (marqueur == MARQUEUR_APP1 && commencePar(jpeg, position + 4, EXIF)) {
                return dansTiff(jpeg, position + 4 + EXIF.length, Math.min(jpeg.length, position + 2 + longueur));
            }
            position += 2 + longueur;
        }
        return NORMALE;
    }

    /** IFD0 de l'en-tête TIFF qui commence à {@code debut} et se termine avant {@code fin}. */
    private static int dansTiff(byte[] octets, int debut, int fin) {
        if (debut + 8 > fin) {
            return NORMALE;
        }
        boolean petitBoutiste = octet(octets, debut) == 'I' && octet(octets, debut + 1) == 'I';
        long decalage = entier32(octets, debut + 4, petitBoutiste);
        if (decalage < 8 || debut + decalage + 2 > fin) {
            return NORMALE;
        }
        int ifd = debut + (int) decalage;
        int entrees = entier16(octets, ifd, petitBoutiste);
        for (int rang = 0; rang < entrees && ifd + 2 + (rang + 1) * 12 <= fin; rang++) {
            int entree = ifd + 2 + rang * 12;
            if (entier16(octets, entree, petitBoutiste) == ETIQUETTE_ORIENTATION) {
                int valeur = entier16(octets, entree + 8, petitBoutiste);
                return valeur >= 1 && valeur <= 8 ? valeur : NORMALE;
            }
        }
        return NORMALE;
    }

    private static boolean commencePar(byte[] octets, int debut, byte[] prefixe) {
        if (debut + prefixe.length > octets.length) {
            return false;
        }
        for (int rang = 0; rang < prefixe.length; rang++) {
            if (octets[debut + rang] != prefixe[rang]) {
                return false;
            }
        }
        return true;
    }

    private static int octet(byte[] octets, int position) {
        return octets[position] & 0xFF;
    }

    private static int entier16(byte[] octets, int position, boolean petitBoutiste) {
        int premier = octet(octets, position);
        int second = octet(octets, position + 1);
        return petitBoutiste ? second << 8 | premier : premier << 8 | second;
    }

    private static long entier32(byte[] octets, int position, boolean petitBoutiste) {
        long haut = entier16(octets, petitBoutiste ? position + 2 : position, petitBoutiste);
        long bas = entier16(octets, petitBoutiste ? position : position + 2, petitBoutiste);
        return haut << 16 | bas;
    }
}

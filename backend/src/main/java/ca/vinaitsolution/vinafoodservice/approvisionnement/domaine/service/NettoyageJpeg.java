package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Nettoyage d'un JPEG par liste blanche (VF-91, ADR 0203) : marqueurs autonomes, tables, en-têtes de trame et de passe, données
 * compressées de chaque passe, APP0 JFIF (vignette retirée) et APP14 Adobe (transformation des couleurs) ; tout autre segment
 * (APP1 à APP15, commentaires, extensions) est retiré, entre les passes d'un JPEG progressif aussi. Coupe à la première fin d'image
 * qui suit des données : images secondaires (MPF, carte de gain) et queue sont retirées. Une passe exige un en-tête de trame lu avant
 * elle (dimensions bornées) ; de l'APP14 Adobe, seuls les 12 octets utiles sont gardés.
 */
final class NettoyageJpeg {

    private static final int MARQUEUR = 0xFF;
    private static final int TEM = 0x01;
    private static final int RST0 = 0xD0;
    private static final int RST7 = 0xD7;
    private static final int FIN_IMAGE = 0xD9;
    private static final int DEBUT_PASSE = 0xDA;
    private static final int APP0 = 0xE0;
    private static final int APP14 = 0xEE;
    private static final int TRAME_PREMIERE = 0xC0;
    private static final int TRAME_DERNIERE = 0xCF;
    private static final int TABLE_HUFFMAN = 0xC4;
    private static final int EXTENSION = 0xC8;
    private static final int CODAGE_ARITHMETIQUE = 0xCC;
    private static final int TABLES_PREMIERE = 0xDB;
    private static final int TABLES_DERNIERE = 0xDF;
    private static final byte[] JFIF = "JFIF\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] ADOBE = "Adobe".getBytes(StandardCharsets.ISO_8859_1);
    /** Charge d'un APP0 JFIF jusqu'aux dimensions de la vignette exclues : identifiant, version, unités, densités. */
    private static final int JFIF_SANS_VIGNETTE = 12;
    /** Charge utile d'un APP14 Adobe : identifiant, version, deux drapeaux, transformation des couleurs. */
    private static final int ADOBE_UTILE = 12;

    private final byte[] octets;
    private final ByteArrayOutputStream sortie;
    private boolean donnees;
    private boolean trame;

    NettoyageJpeg(byte[] octets) {
        this.octets = octets;
        this.sortie = new ByteArrayOutputStream(octets.length);
    }

    byte[] nettoyer() {
        sortie.write(octets, 0, 2);
        int position = 2;
        while (true) {
            AdmissionPhoto.exiger(position + 1 < octets.length && (octets[position] & MARQUEUR) == MARQUEUR);
            int marqueur = octets[position + 1] & MARQUEUR;
            if (marqueur == FIN_IMAGE) {
                AdmissionPhoto.exiger(donnees);
                sortie.write(octets, position, 2);
                return sortie.toByteArray();
            }
            position = marqueur == MARQUEUR ? position + 1 : apres(position, marqueur);
        }
    }

    /** Écrit ou retire l'élément qui commence à {@code position} ; rend la position de l'élément suivant. */
    private int apres(int position, int marqueur) {
        if (marqueur == TEM || marqueur >= RST0 && marqueur <= RST7) {
            sortie.write(octets, position, 2);
            return position + 2;
        }
        AdmissionPhoto.exiger(position + 3 < octets.length);
        int longueur = (int) AdmissionPhoto.entier(octets, position + 2, 2);
        int fin = position + 2 + longueur;
        AdmissionPhoto.exiger(longueur >= 2 && fin <= octets.length && (marqueur != DEBUT_PASSE || trame));
        garder(position, marqueur, fin);
        return marqueur == DEBUT_PASSE ? passe(fin) : fin;
    }

    private void garder(int position, int marqueur, int fin) {
        if (marqueur == APP0 && commencePar(position, fin, JFIF) && fin - position - 4 >= JFIF_SANS_VIGNETTE + 2) {
            sortie.write(new byte[] {(byte) MARQUEUR, (byte) APP0, 0, (byte) (JFIF_SANS_VIGNETTE + 4)}, 0, 4);
            sortie.write(octets, position + 4, JFIF_SANS_VIGNETTE);
            sortie.write(new byte[] {0, 0}, 0, 2);
        } else if (marqueur == APP14 && commencePar(position, fin, ADOBE) && fin - position - 4 >= ADOBE_UTILE) {
            sortie.write(new byte[] {(byte) MARQUEUR, (byte) APP14, 0, (byte) (ADOBE_UTILE + 2)}, 0, 4);
            sortie.write(octets, position + 4, ADOBE_UTILE);
        } else if (estImage(marqueur)) {
            if (estTrame(marqueur)) {
                AdmissionPhoto.exiger(fin - position >= 9);
                AdmissionPhoto.exigerDimensions(AdmissionPhoto.entier(octets, position + 7, 2),
                        AdmissionPhoto.entier(octets, position + 5, 2));
                trame = true;
            }
            sortie.write(octets, position, fin - position);
        }
    }

    /** Données compressées d'une passe, recopiées jusqu'au marqueur qui les suit ({@code FF 00} et RSTn en font partie). */
    private int passe(int depuis) {
        int position = depuis;
        while (position + 1 < octets.length) {
            int suivant = octets[position + 1] & MARQUEUR;
            if ((octets[position] & MARQUEUR) == MARQUEUR && suivant != 0 && (suivant < RST0 || suivant > RST7)) {
                sortie.write(octets, depuis, position - depuis);
                donnees = true;
                return position;
            }
            position++;
        }
        throw AdmissionPhoto.illisible();
    }

    private boolean commencePar(int position, int fin, byte[] identifiant) {
        int debut = position + 4;
        return fin - debut >= identifiant.length
                && Arrays.equals(octets, debut, debut + identifiant.length, identifiant, 0, identifiant.length);
    }

    private static boolean estImage(int marqueur) {
        return marqueur >= TRAME_PREMIERE && marqueur <= TRAME_DERNIERE && marqueur != EXTENSION
                || marqueur >= TABLES_PREMIERE && marqueur <= TABLES_DERNIERE || marqueur == DEBUT_PASSE;
    }

    /** Appelée sur un segment de l'image seulement (marqueur de C0 à DF, extension JPG exclue) : une trame va de C0 à CF. */
    private static boolean estTrame(int marqueur) {
        return marqueur <= TRAME_DERNIERE && marqueur != TABLE_HUFFMAN && marqueur != CODAGE_ARITHMETIQUE;
    }
}

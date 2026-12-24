package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Photos d'essai fabriquées octet par octet (VF-91) : la structure seule compte, rien n'est décodé. Un JPEG minimal (SOI, DQT, SOF0,
 * SOS, données, EOI) et un PNG minimal (IHDR, IDAT, IEND), auxquels on ajoute des métadonnées portant {@link #SECRET}.
 */
public final class PhotosEssai {

    public static final String SECRET = "GPS 46.81N 71.21W";
    public static final byte[] SIGNATURE_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private PhotosEssai() {
    }

    /** Segment JPEG : marqueur, longueur (charge + 2), charge. */
    public static byte[] segment(int marqueur, byte[] charge) {
        int longueur = charge.length + 2;
        return ByteBuffer.allocate(longueur + 2).put((byte) 0xFF).put((byte) marqueur).putShort((short) longueur).put(charge).array();
    }

    public static byte[] segment(int marqueur, String charge) {
        return segment(marqueur, charge.getBytes(StandardCharsets.US_ASCII));
    }

    /** JPEG : SOI, les segments donnés, un en-tête de trame 1 × 1 s'ils n'en ont pas, SOS, données d'image et EOI. */
    public static byte[] jpeg(byte[]... segments) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        sortie.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xD8});
        boolean trame = false;
        for (byte[] segment : segments) {
            sortie.writeBytes(segment);
            trame |= segment.length > 1 && (segment[1] & 0xFF) == 0xC0;
        }
        if (!trame) {
            sortie.writeBytes(sof(1, 1));
        }
        sortie.writeBytes(segment(0xDA, new byte[] {1, 2, 3}));
        sortie.writeBytes(new byte[] {0x11, 0x22, (byte) 0xFF, 0x00, 0x33, (byte) 0xFF, (byte) 0xD9});
        return sortie.toByteArray();
    }

    /** JPEG minimal avec une table de quantification. */
    public static byte[] jpeg() {
        return jpeg(segment(0xDB, new byte[] {0, 1, 2}));
    }

    /** Morceau PNG : longueur, type, données et contrôle CRC-32 du type et des données. */
    public static byte[] morceau(String type, byte[] donnees) {
        CRC32 controle = new CRC32();
        byte[] nom = type.getBytes(StandardCharsets.ISO_8859_1);
        controle.update(nom);
        controle.update(donnees);
        return ByteBuffer.allocate(12 + donnees.length).putInt(donnees.length).put(nom).put(donnees).putInt((int) controle.getValue())
                .array();
    }

    public static byte[] ihdr() {
        return ihdr(1, 1);
    }

    /** En-tête PNG aux dimensions données. */
    public static byte[] ihdr(int largeur, int hauteur) {
        return morceau("IHDR", ByteBuffer.allocate(13).putInt(largeur).putInt(hauteur).put((byte) 8).put((byte) 6).put((byte) 0)
                .put((byte) 0).put((byte) 0).array());
    }

    /** En-tête de trame JPEG de base (SOF0) aux dimensions données, une composante. */
    public static byte[] sof(int largeur, int hauteur) {
        return segment(0xC0, ByteBuffer.allocate(9).put((byte) 8).putShort((short) hauteur).putShort((short) largeur).put((byte) 1)
                .put((byte) 1).put((byte) 0x11).put((byte) 0).array());
    }

    /** APP0 JFIF 1.01 avec une vignette RGB de la taille donnée, remplie du texte {@link #SECRET} répété. */
    public static byte[] jfif(int cote) {
        byte[] vignette = new byte[cote * cote * 3];
        byte[] secret = SECRET.getBytes(StandardCharsets.US_ASCII);
        for (int rang = 0; rang < vignette.length; rang++) {
            vignette[rang] = secret[rang % secret.length];
        }
        return segment(0xE0, ByteBuffer.allocate(14 + vignette.length).put("JFIF\0".getBytes(StandardCharsets.US_ASCII)).put((byte) 1)
                .put((byte) 1).put((byte) 0).putShort((short) 72).putShort((short) 72).put((byte) cote).put((byte) cote).put(vignette)
                .array());
    }

    public static byte[] idat() {
        return morceau("IDAT", new byte[] {0x78, 0x01, 0x01, 0x00});
    }

    public static byte[] iend() {
        return morceau("IEND", new byte[0]);
    }

    /** PNG : signature puis morceaux, dans l'ordre donné. */
    public static byte[] png(byte[]... morceaux) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        sortie.writeBytes(SIGNATURE_PNG);
        for (byte[] morceau : morceaux) {
            sortie.writeBytes(morceau);
        }
        return sortie.toByteArray();
    }

    /** PNG minimal : IHDR, IDAT, IEND. */
    public static byte[] png() {
        return png(ihdr(), idat(), iend());
    }

    public static byte[] concatener(byte[] premier, byte[] second) {
        return ByteBuffer.allocate(premier.length + second.length).put(premier).put(second).array();
    }

    public static boolean contient(byte[] octets, String texte) {
        return new String(octets, StandardCharsets.ISO_8859_1).contains(texte);
    }
}

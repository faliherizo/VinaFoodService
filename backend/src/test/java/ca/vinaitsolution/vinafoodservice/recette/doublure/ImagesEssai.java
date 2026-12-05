package ca.vinaitsolution.vinafoodservice.recette.doublure;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Images fabriquées pour les essais : un fond bleu marqué d'un carré rouge dans le coin supérieur gauche (pour suivre une
 * rotation), des segments EXIF et de commentaire injectés (pour vérifier qu'ils disparaissent), un PNG dont l'en-tête ment sur ses
 * dimensions (pour vérifier qu'il est refusé avant tout décodage).
 */
public final class ImagesEssai {

    public static final String SECRET = "GPS 46.81N 71.21W";

    private ImagesEssai() {
    }

    public static BufferedImage marquee(int largeur, int hauteur, int type) {
        BufferedImage image = new BufferedImage(largeur, hauteur, type);
        Graphics2D pinceau = image.createGraphics();
        pinceau.setColor(Color.BLUE);
        pinceau.fillRect(0, 0, largeur, hauteur);
        pinceau.setColor(Color.RED);
        pinceau.fillRect(0, 0, Math.max(1, largeur / 4), Math.max(1, hauteur / 4));
        pinceau.dispose();
        return image;
    }

    public static byte[] jpeg(int largeur, int hauteur) {
        return encoder(marquee(largeur, hauteur, BufferedImage.TYPE_INT_RGB), "jpeg");
    }

    public static byte[] png(int largeur, int hauteur) {
        return encoder(marquee(largeur, hauteur, BufferedImage.TYPE_INT_ARGB), "png");
    }

    public static byte[] encoder(BufferedImage image, String format) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, format, sortie);
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
        return sortie.toByteArray();
    }

    /** JPEG avec, juste après SOI, un segment APP1 EXIF déclarant {@code orientation} et un commentaire portant {@link #SECRET}. */
    public static byte[] jpegOriente(int largeur, int hauteur, int orientation, boolean petitBoutiste) {
        byte[] jpeg = jpeg(largeur, hauteur);
        byte[] app1 = segment(0xE1, exif(orientation, petitBoutiste));
        byte[] commentaire = segment(0xFE, SECRET.getBytes(StandardCharsets.US_ASCII));
        return ByteBuffer.allocate(jpeg.length + app1.length + commentaire.length).put(jpeg, 0, 2).put(app1).put(commentaire)
                .put(jpeg, 2, jpeg.length - 2).array();
    }

    public static byte[] segment(int marqueur, byte[] charge) {
        int longueur = charge.length + 2;
        return ByteBuffer.allocate(longueur + 2).put((byte) 0xFF).put((byte) marqueur).putShort((short) longueur).put(charge).array();
    }

    /** Charge APP1 : « Exif\0\0 », en-tête TIFF, IFD0 d'une seule entrée (orientation), IFD suivant nul. */
    public static byte[] exif(int orientation, boolean petitBoutiste) {
        ByteBuffer tiff = ByteBuffer.allocate(6 + 8 + 2 + 12 + 4)
                .order(petitBoutiste ? java.nio.ByteOrder.LITTLE_ENDIAN : java.nio.ByteOrder.BIG_ENDIAN);
        tiff.put("Exif".getBytes(StandardCharsets.US_ASCII)).put((byte) 0).put((byte) 0);
        tiff.put(petitBoutiste ? (byte) 'I' : (byte) 'M').put(petitBoutiste ? (byte) 'I' : (byte) 'M').putShort((short) 42).putInt(8);
        tiff.putShort((short) 1).putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) orientation).putShort((short) 0);
        tiff.putInt(0);
        return tiff.array();
    }

    /** PNG réduit à sa signature, un en-tête IHDR annonçant ces dimensions et IEND : rien à décoder. */
    public static byte[] pngAnnonce(int largeur, int hauteur) {
        byte[] ihdr = ByteBuffer.allocate(13).putInt(largeur).putInt(hauteur).put((byte) 8).put((byte) 6).put((byte) 0).put((byte) 0)
                .put((byte) 0).array();
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        byte[] entete = morceau("IHDR", ihdr);
        byte[] fin = morceau("IEND", new byte[0]);
        return ByteBuffer.allocate(signature.length + entete.length + fin.length).put(signature).put(entete).put(fin).array();
    }

    private static byte[] morceau(String type, byte[] donnees) {
        byte[] nom = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(nom);
        crc.update(donnees);
        return ByteBuffer.allocate(12 + donnees.length).putInt(donnees.length).put(nom).put(donnees).putInt((int) crc.getValue()).array();
    }
}

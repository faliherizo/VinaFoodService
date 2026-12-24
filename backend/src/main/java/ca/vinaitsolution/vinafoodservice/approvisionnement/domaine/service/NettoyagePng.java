package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Nettoyage d'un PNG par liste blanche (VF-91, ADR 0203) : seuls les morceaux nécessaires à l'image sont gardés (en-tête, palette,
 * données, fin, transparence, gamma, chromaticités, sRGB, densité, bits significatifs, fond) ; tout autre morceau auxiliaire (texte,
 * Exif, date, profil nommé, provenance) est retiré, un morceau critique inconnu rend la photo illisible, et ce qui suit {@code IEND}
 * est retiré. Chaque morceau a son contrôle CRC-32 exact ; l'en-tête vient en premier, a exactement 13 octets
 * de données et ses dimensions sont bornées.
 */
final class NettoyagePng {

    private static final Set<String> GARDES = Set.of("IHDR", "PLTE", "IDAT", "IEND", "tRNS", "gAMA", "cHRM", "sRGB", "pHYs", "sBIT",
            "bKGD");
    private static final int ENTETE_MORCEAU = 8;
    private static final int CONTROLE = 4;
    /** Longueur exacte des données de l'en-tête : largeur, hauteur, profondeur, couleur, compression, filtre, entrelacement. */
    private static final int ENTETE_IMAGE = 13;

    private final byte[] octets;
    private final ByteArrayOutputStream sortie;

    NettoyagePng(byte[] octets) {
        this.octets = octets;
        this.sortie = new ByteArrayOutputStream(octets.length);
    }

    byte[] nettoyer() {
        int position = FormatPhoto.PNG.longueurSignature();
        sortie.write(octets, 0, position);
        boolean donnees = false;
        while (true) {
            AdmissionPhoto.exiger(position + ENTETE_MORCEAU <= octets.length);
            long longueur = AdmissionPhoto.entier(octets, position, 4);
            AdmissionPhoto.exiger(longueur <= octets.length - position - ENTETE_MORCEAU - CONTROLE);
            String type = new String(octets, position + 4, 4, StandardCharsets.ISO_8859_1);
            AdmissionPhoto.exiger(controleExact(position, (int) longueur));
            exigerOrdre(position, type, (int) longueur);
            donnees |= "IDAT".equals(type);
            int fin = position + ENTETE_MORCEAU + (int) longueur + CONTROLE;
            if (GARDES.contains(type)) {
                sortie.write(octets, position, fin - position);
            }
            if ("IEND".equals(type)) {
                AdmissionPhoto.exiger(donnees);
                return sortie.toByteArray();
            }
            position = fin;
        }
    }

    /** L'en-tête vient d'abord, borne les dimensions ; un morceau critique (majuscule initiale) inconnu ne se lit pas. */
    private void exigerOrdre(int position, String type, int longueur) {
        boolean premier = position == FormatPhoto.PNG.longueurSignature();
        AdmissionPhoto.exiger(premier == "IHDR".equals(type));
        AdmissionPhoto.exiger(GARDES.contains(type) || Character.isLowerCase(type.charAt(0)));
        if (premier) {
            AdmissionPhoto.exiger(longueur == ENTETE_IMAGE);
            AdmissionPhoto.exigerDimensions(AdmissionPhoto.entier(octets, position + ENTETE_MORCEAU, 4),
                    AdmissionPhoto.entier(octets, position + ENTETE_MORCEAU + 4, 4));
        }
    }

    private boolean controleExact(int position, int longueur) {
        CRC32 calcul = new CRC32();
        calcul.update(octets, position + 4, 4 + longueur);
        return calcul.getValue() == AdmissionPhoto.entier(octets, position + ENTETE_MORCEAU + longueur, 4);
    }
}

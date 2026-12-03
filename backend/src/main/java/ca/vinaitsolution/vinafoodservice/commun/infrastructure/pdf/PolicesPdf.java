package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Polices intégrées d'un document (Noto Sans, OFL 1.1 — ADR 0028), en sous-ensemble avec correspondance Unicode :
 * le texte reste réel et extractible. Rend aussi tout texte affichable : un caractère de contrôle devient une espace,
 * un caractère absent de la police un « ? », pour que le rendu n'échoue jamais sur une donnée saisie. Largeurs et
 * caractères affichables sont mémorisés par caractère : un rapport de 5 000 lignes n'interroge la police qu'une fois
 * par caractère distinct (PDFBox n'applique pas de crénage : la largeur d'un texte est la somme de ses caractères).
 */
public final class PolicesPdf {

    static final String REMPLACEMENT = "?";

    private final PDFont normale;
    private final PDFont grasse;
    private final Map<Integer, String> affichables = new HashMap<>();
    private final Map<Integer, Float> largeursNormales = new HashMap<>();
    private final Map<Integer, Float> largeursGrasses = new HashMap<>();

    PolicesPdf(PDFont normale, PDFont grasse) {
        this.normale = normale;
        this.grasse = grasse;
    }

    public static PolicesPdf charger(PDDocument pdf, byte[] normale, byte[] grasse) throws IOException {
        return new PolicesPdf(integrer(pdf, normale), integrer(pdf, grasse));
    }

    /**
     * Police intégrée en sous-ensemble, sans substitution de glyphes (GSUB) : en écriture latine, elle n'apporte que des
     * ligatures, coûte l'essentiel du temps de rendu d'un long tableau (analyse de chaque texte par expression
     * régulière) et compliquerait l'extraction du texte par les technologies d'assistance.
     */
    private static PDFont integrer(PDDocument pdf, byte[] contenu) throws IOException {
        TrueTypeFont police = new TTFParser().parse(new RandomAccessReadBuffer(contenu));
        pdf.registerTrueTypeFontForClosing(police);
        police.setEnableGsub(false);
        return PDType0Font.load(pdf, police, true);
    }

    public PDFont police(boolean estGrasse) {
        return estGrasse ? grasse : normale;
    }

    /** Largeur en points du texte (déjà affichable) dans cette police et ce corps. */
    public float largeur(String texte, boolean estGrasse, float taille) {
        Map<Integer, Float> largeurs = estGrasse ? largeursGrasses : largeursNormales;
        PDFont police = police(estGrasse);
        double milliemes = texte.codePoints()
                .mapToDouble(point -> largeurs.computeIfAbsent(point, cle -> mesurer(police, cle))).sum();
        return (float) (milliemes / 1000 * taille);
    }

    private static float mesurer(PDFont police, int point) {
        try {
            return police.getStringWidth(Character.toString(point));
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Texte dont chaque caractère existe dans les deux polices ; blancs et contrôles ramenés à une espace simple. */
    public String affichable(String texte) {
        StringBuilder resultat = new StringBuilder(texte.length());
        texte.codePoints().forEach(point -> resultat.append(affichables.computeIfAbsent(point, this::caractere)));
        return resultat.toString().replaceAll(" {2,}", " ").strip();
    }

    private String caractere(int point) {
        if (Character.isISOControl(point) || Character.isWhitespace(point)) {
            return " ";
        }
        String caractere = Character.toString(point);
        return estEncodable(normale, caractere) && estEncodable(grasse, caractere) ? caractere : REMPLACEMENT;
    }

    private static boolean estEncodable(PDFont police, String caractere) {
        try {
            police.encode(caractere);
            return true;
        } catch (IllegalArgumentException | IOException absent) {
            return false;
        }
    }
}

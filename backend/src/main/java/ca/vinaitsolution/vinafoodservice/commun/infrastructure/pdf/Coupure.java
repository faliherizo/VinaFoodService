package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Coupe un texte en lignes d'au plus {@code largeurMax} points : au mot, et au caractère pour un mot plus large que la
 * ligne (identifiant, adresse). Un texte vide ne donne aucune ligne.
 */
public final class Coupure {

    private Coupure() {
    }

    public static List<String> lignes(String texte, double largeurMax, ToDoubleFunction<String> mesure) {
        List<String> lignes = new ArrayList<>();
        String courante = "";
        for (String mot : texte.split(" ")) {
            String candidate = courante.isEmpty() ? mot : courante + " " + mot;
            if (mesure.applyAsDouble(candidate) <= largeurMax) {
                courante = candidate;
                continue;
            }
            if (!courante.isEmpty()) {
                lignes.add(courante);
            }
            courante = couperMot(mot, largeurMax, mesure, lignes);
        }
        if (!courante.isEmpty()) {
            lignes.add(courante);
        }
        return lignes;
    }

    /** Ajoute aux lignes les morceaux complets d'un mot trop large et rend son dernier morceau, à compléter. */
    private static String couperMot(String mot, double largeurMax, ToDoubleFunction<String> mesure,
                                    List<String> lignes) {
        StringBuilder morceau = new StringBuilder();
        mot.codePoints().forEach(point -> {
            String suivant = morceau + Character.toString(point);
            if (!morceau.isEmpty() && mesure.applyAsDouble(suivant) > largeurMax) {
                lignes.add(morceau.toString());
                morceau.setLength(0);
            }
            morceau.appendCodePoint(point);
        });
        return morceau.toString();
    }
}

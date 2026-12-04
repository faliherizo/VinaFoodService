package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Nom du mets d'une recette (ex. « Poulet à la crème »), unique dans le tenant (EF-01). La comparaison ignore la casse, les espaces
 * de bord et les espaces répétés, mais pas les accents ({@link #normalise()}).
 */
public record NomMets(String valeur) {

    static final String INVALIDE = "recette.mets.nom-invalide";
    private static final Textes.Bornes BORNES = new Textes.Bornes(2, 120);

    public NomMets {
        valeur = Textes.lire(valeur, BORNES, "nom", INVALIDE);
    }

    /** Clé d'unicité du mets : forme NFC, minuscules, espaces réduits à un seul. */
    public String normalise() {
        return Normalizer.normalize(valeur, Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}

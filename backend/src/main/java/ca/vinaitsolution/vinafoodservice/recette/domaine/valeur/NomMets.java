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
        return cle(valeur);
    }

    /**
     * Même forme que {@link #normalise()} pour un texte quelconque (une recherche, par exemple), sans les bornes d'un nom : la
     * recherche et la clé d'unicité ne peuvent pas diverger.
     */
    public static String cle(String texte) {
        return Normalizer.normalize(texte.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}

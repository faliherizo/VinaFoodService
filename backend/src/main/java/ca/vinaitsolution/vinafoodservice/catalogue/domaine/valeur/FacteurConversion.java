package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/**
 * Nombre d'unités principales de la denrée contenues dans une autre unité (ADR 0103) : « 1 caisse = 18 kg » a pour facteur 18.
 * Strictement positif, au plus 1 000 000, au plus 6 décimales ; jamais de flottant.
 */
public record FacteurConversion(BigDecimal valeur) {

    static final String CONVERSION_INVALIDE = "catalogue.conversion.facteur-invalide";
    static final String ARTICLE_INVALIDE = "catalogue.article.facteur-invalide";
    private static final Decimaux.Borne BORNE = new Decimaux.Borne(new BigDecimal("1000000"), false, 6);

    public FacteurConversion {
        if (!Decimaux.estAdmis(valeur, BORNE)) {
            throw new IllegalArgumentException("Facteur de conversion hors bornes");
        }
        valeur = Decimaux.canonique(valeur);
    }

    /** @throws ValidationEchouee sur le champ {@code conversions} si le facteur saisi pour une conversion est hors bornes */
    public static FacteurConversion deConversion(BigDecimal saisi) {
        return lire(saisi, "conversions", CONVERSION_INVALIDE);
    }

    /** @throws ValidationEchouee sur le champ {@code facteur} si le facteur saisi pour un article est hors bornes */
    public static FacteurConversion dArticle(BigDecimal saisi) {
        return lire(saisi, "facteur", ARTICLE_INVALIDE);
    }

    private static FacteurConversion lire(BigDecimal saisi, String champ, String code) {
        if (!Decimaux.estAdmis(saisi, BORNE)) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        return new FacteurConversion(saisi);
    }
}

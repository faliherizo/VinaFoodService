package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Valeurs nutritives d'une denrée (EF-30) : par 100 g, ou par une portion déclarée (quantité dans une unité du tenant). Chaque
 * nutriment déclaré a une quantité de 0 à 100 000 dans l'unité du tableau de la valeur nutritive, au plus 3 décimales ; un
 * nutriment non déclaré est inconnu, jamais compté à 0.
 */
public record ValeursNutritives(BaseNutritive base, Optional<Quantite> portion, Map<Nutriment, BigDecimal> quantites,
                                Optional<SourceValeurs> source) {

    public static final String PORTION_REQUISE = "catalogue.nutrition.portion-requise";
    public static final String PORTION_INVALIDE = "catalogue.nutrition.portion-invalide";
    public static final String QUANTITE_INVALIDE = "catalogue.nutrition.quantite-invalide";
    private static final BigDecimal MAXIMUM = new BigDecimal("100000");
    private static final Decimaux.Borne BORNE_PORTION = new Decimaux.Borne(MAXIMUM, false, 3);
    private static final Decimaux.Borne BORNE_QUANTITE = new Decimaux.Borne(MAXIMUM, true, 3);

    public ValeursNutritives {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(source, "source");
        portion = base == BaseNutritive.PORTION ? exigerPortion(portion) : Optional.empty();
        quantites = valider(quantites);
    }

    private static Optional<Quantite> exigerPortion(Optional<Quantite> portion) {
        Quantite declaree = portion.orElseThrow(() -> ValidationEchouee.surLeChamp("portion", PORTION_REQUISE));
        if (!Decimaux.estAdmis(declaree.valeur(), BORNE_PORTION)) {
            throw ValidationEchouee.surLeChamp("portion", PORTION_INVALIDE);
        }
        return portion;
    }

    private static Map<Nutriment, BigDecimal> valider(Map<Nutriment, BigDecimal> quantites) {
        Map<Nutriment, BigDecimal> validees = new EnumMap<>(Nutriment.class);
        quantites.forEach((nutriment, quantite) -> {
            if (!Decimaux.estAdmis(quantite, BORNE_QUANTITE)) {
                throw ValidationEchouee.surLeChamp("nutriments", QUANTITE_INVALIDE);
            }
            validees.put(nutriment, Decimaux.canonique(quantite));
        });
        return Map.copyOf(validees);
    }
}

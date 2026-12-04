package ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Valeurs quotidiennes du tableau de la valeur nutritive canadien (Règlement sur les aliments et drogues, tableau des valeurs
 * quotidiennes) : lipides 75 g, lipides saturés et trans ensemble 20 g (pourcentage porté par la ligne des saturés), sodium
 * 2 300 mg, fibres 28 g, sucres 100 g, potassium 3 400 mg, calcium 1 300 mg, fer 18 mg. Arrondi à l'entier le plus proche.
 */
public final class PolitiqueValeursQuotidiennesSanteCanada implements PolitiqueValeursQuotidiennes {

    public static final String REFERENCE = "SANTE_CANADA";
    private static final BigDecimal CENT = new BigDecimal("100");
    private static final Map<Nutriment, BigDecimal> VALEURS = Map.of(
            Nutriment.LIPIDES, new BigDecimal("75"),
            Nutriment.LIPIDES_SATURES, new BigDecimal("20"),
            Nutriment.SODIUM, new BigDecimal("2300"),
            Nutriment.FIBRES, new BigDecimal("28"),
            Nutriment.SUCRES, new BigDecimal("100"),
            Nutriment.POTASSIUM, new BigDecimal("3400"),
            Nutriment.CALCIUM, new BigDecimal("1300"),
            Nutriment.FER, new BigDecimal("18"));

    @Override
    public String reference() {
        return REFERENCE;
    }

    @Override
    public Map<Nutriment, Integer> pourcentages(Map<Nutriment, BigDecimal> quantites) {
        Map<Nutriment, Integer> pourcentages = new EnumMap<>(Nutriment.class);
        VALEURS.forEach((nutriment, valeurQuotidienne) -> quantiteComptee(nutriment, quantites).ifPresent(quantite ->
                pourcentages.put(nutriment, quantite.multiply(CENT).divide(valeurQuotidienne, 0, RoundingMode.HALF_UP).intValueExact())));
        return Map.copyOf(pourcentages);
    }

    /** Les lipides trans s'ajoutent aux saturés, qui seuls déclenchent la ligne (pas de pourcentage sans saturés déclarés). */
    private static Optional<BigDecimal> quantiteComptee(Nutriment nutriment, Map<Nutriment, BigDecimal> quantites) {
        Optional<BigDecimal> declaree = Optional.ofNullable(quantites.get(nutriment));
        if (nutriment != Nutriment.LIPIDES_SATURES) {
            return declaree;
        }
        BigDecimal trans = quantites.getOrDefault(Nutriment.LIPIDES_TRANS, BigDecimal.ZERO);
        return declaree.map(satures -> satures.add(trans));
    }
}

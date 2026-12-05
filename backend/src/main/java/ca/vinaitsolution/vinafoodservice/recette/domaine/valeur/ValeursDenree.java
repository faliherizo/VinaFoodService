package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Valeurs nutritives déclarées d'une denrée, vues du bottin (ADR 0118) : « pour 100 g » si {@code portion} est vide, sinon « par
 * portion » de cette quantité. Un nutriment absent de {@code quantites} est inconnu, jamais nul.
 */
public record ValeursDenree(Optional<Quantite> portion, Map<String, BigDecimal> quantites) {

    public static final BigDecimal CENT_GRAMMES = new BigDecimal("100");

    public ValeursDenree {
        Objects.requireNonNull(portion, "portion");
        quantites = Map.copyOf(quantites);
    }

    public static ValeursDenree pourCentGrammes(Map<String, BigDecimal> quantites) {
        return new ValeursDenree(Optional.empty(), quantites);
    }

    public static ValeursDenree parPortion(Quantite portion, Map<String, BigDecimal> quantites) {
        return new ValeursDenree(Optional.of(portion), quantites);
    }
}

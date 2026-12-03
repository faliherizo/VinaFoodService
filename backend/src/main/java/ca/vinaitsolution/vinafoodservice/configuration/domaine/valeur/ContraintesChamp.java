package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Contraintes d'un champ : longueur maximale (TEXTE), bornes (NOMBRE), catalogue du tenant (LISTE). */
public record ContraintesChamp(Optional<Integer> longueurMaximale, Optional<BigDecimal> minimum, Optional<BigDecimal> maximum,
                               Optional<UUID> catalogue) {

    public static final ContraintesChamp AUCUNE = new ContraintesChamp(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public ContraintesChamp {
        Objects.requireNonNull(longueurMaximale, "longueurMaximale");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(maximum, "maximum");
        Objects.requireNonNull(catalogue, "catalogue");
    }
}

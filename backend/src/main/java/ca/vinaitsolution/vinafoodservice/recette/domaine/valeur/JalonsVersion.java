package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Instants d'une version : création, activation, remplacement. */
public record JalonsVersion(Instant creeeLe, Optional<Instant> activeeLe, Optional<Instant> remplaceeLe) {

    public JalonsVersion {
        Objects.requireNonNull(creeeLe, "creeeLe");
        Objects.requireNonNull(activeeLe, "activeeLe");
        Objects.requireNonNull(remplaceeLe, "remplaceeLe");
    }

    public static JalonsVersion creeeLe(Instant instant) {
        return new JalonsVersion(instant, Optional.empty(), Optional.empty());
    }
}

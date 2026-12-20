package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Ce qui a été consulté, quand et pourquoi ; jamais la valeur révélée. */
public record Consultation(NatureConsultation nature, UUID personne, UUID element, Optional<String> motif,
                           Instant moment) {

    public Consultation {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(personne, "personne");
        Objects.requireNonNull(element, "element");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(moment, "moment");
    }
}

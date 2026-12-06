package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Valeur d'un repas d'un jour (EF-63) : présences réelles, ou portions servies sommées sur les mets du repas. */
public record ValeurRepasPilotageVue(LocalDate jour, UUID typeRepasId, BigDecimal valeur) {

    public ValeurRepasPilotageVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(valeur, "valeur");
    }
}

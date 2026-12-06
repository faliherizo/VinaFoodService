package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Portions servies d'un mets à un repas d'un jour (VF-17) : ce que la popularité observe. */
public record PortionServieVue(LocalDate jour, UUID typeRepasId, UUID recetteId, BigDecimal servies) {

    public PortionServieVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(servies, "servies");
    }
}

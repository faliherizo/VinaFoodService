package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Surplus du registre de production vu du menu (EF-48) : mets, portions, jour du repas et date limite. */
public record SurplusMenuVue(UUID id, UUID recetteId, String nomMets, BigDecimal portions, LocalDate jour, LocalDate utiliserAuPlusTard) {

    public SurplusMenuVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nomMets, "nomMets");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
    }
}

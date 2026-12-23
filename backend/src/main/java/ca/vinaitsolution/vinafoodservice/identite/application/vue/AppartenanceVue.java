package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une période d'appartenance d'un utilisateur (ADR 0201) : au donneur d'ordre ({@code partenaireId} vide) ou à une organisation
 * partenaire ; {@code [debut, fin)}, sans fin si elle est en cours.
 */
public record AppartenanceVue(boolean donneurOrdre, Optional<UUID> partenaireId, LocalDate debut, Optional<LocalDate> fin) {

    public AppartenanceVue {
        Objects.requireNonNull(partenaireId, "partenaireId");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }

    /** La période comprend-elle ce jour (début inclus, fin exclue) ? */
    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(debut) && fin.map(jour::isBefore).orElse(true);
    }
}

package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Réemploi de chaque surplus utilisable d'un site un jour (EF-48, registre des surplus) : la décision enregistrée (acceptée ou
 * refusée) l'emporte ; sinon la proposition du cycle en cours, ou aucune et la date avant laquelle le congeler.
 */
public record ReemploisVue(LocalDate jour, Optional<UUID> cycleId, List<Reemploi> reemplois) {

    /** {@code etat} : PROPOSE, ACCEPTE, REFUSE ou AUCUN. */
    public record Reemploi(UUID surplusId, String etat, Optional<Service> service, Optional<UUID> remplaceId,
                           Optional<LocalDate> congelerAvant) {
    }

    /** Service où le surplus est (ou serait) réemployé : date, jour du cycle, type de repas. */
    public record Service(LocalDate date, int jourCycle, UUID typeRepasId) {
    }

    public ReemploisVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(cycleId, "cycleId");
        reemplois = List.copyOf(reemplois);
    }
}

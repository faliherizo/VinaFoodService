package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Montant reçu d'une denrée d'un fournisseur à un site pendant une période (VF-51), au prix de la réception. */
public record AchatPilotageVue(UUID siteId, Provenance provenance, Denree denree, BigDecimal montant) {

    /** Fournisseur et famille d'aliments de la denrée (vide : denrée inconnue du catalogue). */
    public record Provenance(UUID fournisseurId, Optional<UUID> familleId) {

        public Provenance {
            Objects.requireNonNull(fournisseurId, "fournisseurId");
            Objects.requireNonNull(familleId, "familleId");
        }
    }

    /** Denrée reçue et son nom figé à la commande. */
    public record Denree(UUID id, String nom) {

        public Denree {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    public AchatPilotageVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(montant, "montant");
    }
}

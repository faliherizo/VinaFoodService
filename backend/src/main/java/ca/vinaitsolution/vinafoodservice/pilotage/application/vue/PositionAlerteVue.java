package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Position d'une denrée lue pour les alertes : nom, stock théorique et unité principale, dernier compte et son écart. */
public record PositionAlerteVue(UUID denreeId, String nom, UUID uniteId, BigDecimal theorique, Optional<Compte> dernierCompte) {

    /** Quantité comptée, instant, écart en pourcentage du théorique d'alors (vide : théorique nul). */
    public record Compte(BigDecimal quantite, Instant le, Optional<BigDecimal> ecartPourcentage) {

        public Compte {
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(ecartPourcentage, "ecartPourcentage");
        }
    }

    public PositionAlerteVue {
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(uniteId, "uniteId");
        Objects.requireNonNull(theorique, "theorique");
        Objects.requireNonNull(dernierCompte, "dernierCompte");
    }
}

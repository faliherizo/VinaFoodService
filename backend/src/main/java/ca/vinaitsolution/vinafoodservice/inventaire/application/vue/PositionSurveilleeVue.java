package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Position d'une denrée publiée aux alertes (VF-14) : nom, stock théorique dans l'unité principale, et le compte de la dernière
 * prise terminée avec son écart au théorique d'alors (vide si la denrée n'a jamais été comptée).
 */
public record PositionSurveilleeVue(UUID denreeId, String nom, UUID unitePrincipaleId, BigDecimal theorique,
                                    Optional<Compte> dernierCompte) {

    /** Quantité comptée, instant du compte, écart en quantité et en pourcentage du théorique (vide : théorique nul). */
    public record Compte(BigDecimal quantite, Instant le, BigDecimal ecart, Optional<BigDecimal> ecartPourcentage) {

        public Compte {
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(ecart, "ecart");
            Objects.requireNonNull(ecartPourcentage, "ecartPourcentage");
        }
    }

    public PositionSurveilleeVue {
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unitePrincipaleId, "unitePrincipaleId");
        Objects.requireNonNull(theorique, "theorique");
        Objects.requireNonNull(dernierCompte, "dernierCompte");
    }
}

package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Article d'une prise (EF-32) : unités de compte, compte, et le théorique seulement s'il est révélé (comptage à l'aveugle, EF-63). */
public record LignePriseVue(UUID denreeId, String code, String nom, UUID unitePrincipaleId, List<UUID> unites, Optional<BigDecimal> quantite,
                            boolean aConfirmer, Optional<Revele> revele) {

    public LignePriseVue {
        unites = List.copyOf(unites);
    }

    /** Théorique, écart et pourcentage, révélés hors du comptage à l'aveugle, pour un compte à confirmer ou une prise terminée. */
    public record Revele(BigDecimal theorique, Optional<BigDecimal> ecart, Optional<BigDecimal> ecartPourcentage) {
    }
}

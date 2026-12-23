package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Dernier prévisionnel saisi pour un site et une semaine par un même auteur : un prestataire, ou aucun (donneur d'ordre, saisie
 * antérieure à VF-75) ; avec son instant, pour retenir la saisie de la semaine (ADR 0195).
 */
public record PrevisionnelSaisiVue(UUID siteId, SemaineIso semaine, BigDecimal montant, Optional<UUID> prestataire, Instant saisiLe) {

    public PrevisionnelSaisiVue {
        Objects.requireNonNull(prestataire, "prestataire");
        Objects.requireNonNull(saisiLe, "saisiLe");
    }
}

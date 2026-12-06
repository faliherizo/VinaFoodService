package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Objet à échéance lu pour les alertes (couche anticorruption) : lot en stock, produit congelé ou surplus de production — nom,
 * repère (numéro du lot, s'il y en a un), échéance, quantité restante et son unité (vide : portions).
 */
public record EcheanceAlerteVue(UUID id, String nom, Optional<String> repere, LocalDate echeance, BigDecimal quantite,
                                Optional<UUID> uniteId) {

    public EcheanceAlerteVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(repere, "repere");
        Objects.requireNonNull(echeance, "echeance");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(uniteId, "uniteId");
    }
}

package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Production d'un mets à un repas : portions planifiées, produites et servies, écart, motif, état et dernière saisie. */
public record ProductionVue(UUID id, UUID typeRepasId, UUID recetteId, String nomMets, Quantites quantites,
                            Optional<String> motifEcart, String saisiePar, Instant saisieLe) {

    /** Portions et ce qu'on en déduit : écart planifié / produit (en %) et état. */
    public record Quantites(BigDecimal planifiee, Optional<BigDecimal> produite, Optional<BigDecimal> servie,
                            Optional<BigDecimal> ecartPourcentage, String etat) {
    }
}

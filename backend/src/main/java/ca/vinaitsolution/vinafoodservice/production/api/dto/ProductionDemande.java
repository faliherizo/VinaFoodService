package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Production d'un repas : de 1 à 30 mets distincts, en portions ; motif exigé au-delà du seuil d'écart du tenant. */
public record ProductionDemande(UUID siteId, LocalDate jour, UUID typeRepasId, List<LigneProductionDemande> lignes) {

    /** Un mets : planifié (obligatoire), produit et servi (facultatifs), motif de l'écart. */
    public record LigneProductionDemande(UUID recetteId, BigDecimal planifiee, BigDecimal produite, BigDecimal servie, String motifEcart) {
    }
}

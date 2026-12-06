package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Productions d'un site pour un jour, en portions ; seuil d'écart du tenant au-delà duquel un motif est exigé. */
public record JourneeProductionReponse(UUID siteId, LocalDate jour, int seuilEcartPourcentage, List<Production> productions) {

    /**
     * Un mets d'un repas ; {@code produite}, {@code servie}, {@code ecartPourcentage} et {@code motifEcart} sont nuls tant qu'ils
     * ne sont pas saisis ; {@code etat} : {@code PREVU}, {@code PRODUIT} ou {@code SERVI}.
     */
    public record Production(UUID id, UUID typeRepasId, UUID recetteId, String nomMets, BigDecimal planifiee, BigDecimal produite,
                             BigDecimal servie, BigDecimal ecartPourcentage, String motifEcart, String etat, String saisiePar,
                             Instant saisieLe) {
    }
}

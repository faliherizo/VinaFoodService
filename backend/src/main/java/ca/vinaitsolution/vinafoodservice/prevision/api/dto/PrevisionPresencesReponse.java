package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Prévision des présences d'un site, par jour et type de repas, expliquée par ses facteurs (VF-16, ADR 0104). {@code reel} et
 * {@code ecart} sont absents tant que le réel n'est pas saisi.
 */
public record PrevisionPresencesReponse(String strategie, long version, boolean typesRepasDesignes, List<Ligne> lignes) {

    /** Un repas d'un jour. */
    public record Ligne(LocalDate jour, UUID typeRepasId, int prevu, int prevision, int minimum, int maximum, Integer reel,
                        Integer ecart, String strategie, boolean repli, List<Facteur> facteurs) {
    }

    /** Un facteur de la recommandation : sa source, son type éventuel, sa valeur et son effet en personnes. */
    public record Facteur(String source, UUID typeId, String detail, BigDecimal valeur, int effet) {
    }
}

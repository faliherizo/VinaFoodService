package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Popularité relative estimée des choix d'un repas (EF-23, ADR 0104) : jour de référence, repas, types offerts ensemble, stratégie,
 * estimée ou non (trop peu d'observations), repli (critères relâchés), services retenus, parts décroissantes et facteurs.
 */
public record PopulariteReponse(LocalDate jour, UUID typeRepasId, List<UUID> typesPlat, String strategie, boolean estimee, boolean repli,
                                int observations, List<PartPopulariteReponse> parts, List<FacteurPopulariteReponse> facteurs) {
}

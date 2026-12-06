package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Popularité prévue d'un repas du cycle (VF-17) : date où il sera servi, estimée ou non, repli, services retenus, ses mets dans
 * l'ordre servi et les facteurs publiés par la prévision (ADR 0104).
 */
public record PopulariteRepasCycleReponse(int jour, UUID typeRepasId, LocalDate dateReference, boolean estimee, boolean repli,
                                          int observations, List<PopulariteMetsReponse> mets,
                                          List<FacteurPopulariteCycleReponse> facteurs) {
}

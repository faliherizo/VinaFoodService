package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Quantités recommandées des mets d'un repas d'un site, expliquées (VF-18, EF-25, EF-64 ; ADR 0104, 0138) : stratégie et version des
 * paramètres du tenant, déduction des surplus, jour et repas, présence d'un menu approuvé, présences prévues ({@code frequentation},
 * absente si les types de repas ne sont pas désignés), popularité des choix (absente sans mets connu ou au-delà de 8 types) et mets.
 */
public record QuantitesRecommandeesReponse(String strategie, long version, boolean deduireSurplus, LocalDate jour, UUID typeRepasId,
                                           boolean menuPublie, FrequentationRepasReponse frequentation, PopulariteReponse popularite,
                                           List<MetsRecommandeReponse> mets) {
}

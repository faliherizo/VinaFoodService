package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Proposition expliquée (VF-19) : clé à rappeler pour la décider, repas visé (jour du cycle, type, date du service), mets remplacé
 * ({@code null} : ajout) et proposé, surplus réemployé ({@code datee} : le cycle n'est pas modifié), gain et facteurs.
 */
public record PropositionReponse(String cle, String strategie, int jour, UUID typeRepasId, LocalDate date, MetsRecommandeReponse remplace,
                                 MetsRecommandeReponse propose, UUID surplusId, boolean datee, BigDecimal gain,
                                 List<FacteurRecommandationReponse> facteurs) {
}

package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Recommandations d'une stratégie pour un cycle (VF-19) : cycle lu, stratégies offertes, horizon, propositions, surplus sans réemploi. */
public record RecommandationsReponse(UUID cycleId, long version, String etat, boolean modifiable, String strategie, List<String> strategies,
                                     LocalDate du, LocalDate au, List<PropositionReponse> propositions,
                                     List<ReemploiIntrouvableReponse> introuvables, List<FacteurRecommandationReponse> facteurs) {
}

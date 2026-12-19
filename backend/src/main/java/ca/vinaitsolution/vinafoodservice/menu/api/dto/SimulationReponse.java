package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Simulation d'un scénario, expliquée (VF-20, EF-28, EF-64) : cycle (version, état, modifiable), période, instant du calcul, montants
 * visibles ({@code cout.lire} sur le site), coût et achats partiels, scénario enregistré ({@code null} : simulation libre),
 * indicateurs, mets, denrées, variations appliquées, facteurs d'ensemble et contingents présents sur la période (VF-42). Aucune donnée
 * réelle n'est modifiée.
 */
public record SimulationReponse(UUID cycleId, long version, String etat, boolean modifiable, LocalDate du, LocalDate au, int jours,
                                Instant calculeLe, boolean montantsVisibles, PartielsSimulationReponse partiels,
                                ScenarioResumeReponse scenario, List<IndicateurSimuleReponse> indicateurs, List<MetsSimuleReponse> mets,
                                List<DenreeSimuleeReponse> denrees, List<VariationSimuleeReponse> variations,
                                List<FacteurRecommandationReponse> facteurs, List<ContingentSimuleReponse> contingents) {
}

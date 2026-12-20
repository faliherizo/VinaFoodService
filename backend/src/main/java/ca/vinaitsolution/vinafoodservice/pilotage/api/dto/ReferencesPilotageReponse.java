package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.Map;

/**
 * Sites lisibles, organisation entière, rapports, périodicités et axes ouverts à l'utilisateur ; pour chaque rapport, les axes ouverts
 * qu'il admet (VF-51).
 */
public record ReferencesPilotageReponse(List<SitePilotageReponse> sites, boolean organisationEntiere, List<String> rapports,
                                        List<String> periodicites, List<String> axes, Map<String, List<String>> axesParRapport) {
}

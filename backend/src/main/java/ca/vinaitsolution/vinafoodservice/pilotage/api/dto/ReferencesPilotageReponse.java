package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;

/** Sites lisibles, organisation entière, rapports, périodicités et axes ouverts à l'utilisateur. */
public record ReferencesPilotageReponse(List<SitePilotageReponse> sites, boolean organisationEntiere, List<String> rapports,
                                        List<String> periodicites, List<String> axes) {
}

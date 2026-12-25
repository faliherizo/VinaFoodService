package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/**
 * Stratégie du coût par convive retenue par le tenant et sa version (0 : jamais fixée), celle qui s'applique (les parts égales si le
 * logiciel n'offre plus la retenue) et les stratégies offertes (VF-89, ADR 0204).
 */
public record ParametresCoutReponse(String strategie, long version, String appliquee, List<String> strategies) {
}

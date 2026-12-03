package ca.vinaitsolution.vinafoodservice.incident.api.dto;

import java.time.Instant;

/** Les six rubriques de CT-10.15.04 b. */
public record RubriquesDemande(String renseignementsVises, String circonstances, Instant periodeDebut, Instant periodeFin,
                               Instant priseConnaissance, long personnesConcernees, long personnesAuQuebec, String mesures) {
}

package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Affectation d'un prestataire à un site ; {@code fin} facultative (exclue). */
public record NouvelleAffectationDemande(UUID installationId, LocalDate debut, LocalDate fin) {
}

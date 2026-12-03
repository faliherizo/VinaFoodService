package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record RemplacementCorrespondanceDemande(UUID valeurId, LocalDate date) {
}

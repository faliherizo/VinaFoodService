package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.LocalDate;

/** Filtres du journal des consultations : acteur, période de jours inclusifs, page. */
public record ConsultationsDemande(String acteur, LocalDate debut, LocalDate fin, Integer page, Integer taille) {
}

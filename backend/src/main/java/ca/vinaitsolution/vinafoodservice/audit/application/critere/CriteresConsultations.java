package ca.vinaitsolution.vinafoodservice.audit.application.critere;

import java.time.LocalDate;
import java.util.Optional;

/** Filtres du journal des consultations (MT-09 c, règle 1) : acteur, période de jours inclusifs. */
public record CriteresConsultations(Optional<String> acteur, Optional<LocalDate> debut, Optional<LocalDate> fin) {
}

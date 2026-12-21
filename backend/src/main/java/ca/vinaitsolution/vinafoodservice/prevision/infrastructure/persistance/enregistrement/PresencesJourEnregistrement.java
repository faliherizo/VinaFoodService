package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement;

import java.time.LocalDate;
import java.util.UUID;

/** Présences réelles d'un site à un jour, tous repas confondus. */
public record PresencesJourEnregistrement(UUID siteId, LocalDate jour, long nombre) {
}

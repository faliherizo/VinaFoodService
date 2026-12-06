package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

/** Paramètres de requête d'une évolution : type de rapport, périodicité, jour de la dernière période, nombre (2 à 12), site. */
public record EvolutionCoutsDemande(String rapport, String periodicite, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate jusquAu,
                                    Integer nombre, UUID siteId) {
}

package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Paramètres de requête d'un rapport ou de son export : type de rapport ({@code SERVI}, {@code PERTES}), périodicité, un jour de la
 * période A (requis) et de la période B (facultative), axe, site facultatif, page et taille (rapport seulement).
 */
public record RapportCoutsDemande(String rapport, String periodicite, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodeA,
                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodeB, String axe, UUID siteId,
                                  Integer page, Integer taille) {
}

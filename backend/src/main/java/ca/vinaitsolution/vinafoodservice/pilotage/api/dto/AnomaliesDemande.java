package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Filtres et page de la liste des anomalies : site, type, état (sans état : à examiner et prises en charge), premier jour examiné
 * (31 jours au plus ; 14 par défaut), page, taille.
 */
public record AnomaliesDemande(UUID siteId, String type, String etat, LocalDate depuis, Integer page, Integer taille) {
}

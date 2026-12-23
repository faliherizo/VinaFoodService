package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Filtres de l'export des anomalies (VF-83), ceux de la liste sans la pagination : site, type, état (sans état : à examiner et prises
 * en charge), premier jour examiné (31 jours au plus ; 14 par défaut).
 */
public record ExportAnomaliesDemande(UUID siteId, String type, String etat, LocalDate depuis) {
}

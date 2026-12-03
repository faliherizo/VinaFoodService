package ca.vinaitsolution.vinafoodservice.retention.api.dto;

import java.util.Map;

/** Durées actives et d'archivage en jours par catégorie ; une catégorie absente n'a pas de durée. */
public record DureesDemande(Map<String, Integer> durees, Map<String, Integer> archivages) {
}

package ca.vinaitsolution.vinafoodservice.notification.api.dto;

import java.util.List;
import java.util.Map;

/** Adresses par type de notification ; un type absent ou vide n'a aucun destinataire. */
public record DestinatairesDemande(Map<String, List<String>> destinataires) {
}

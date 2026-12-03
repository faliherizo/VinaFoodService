package ca.vinaitsolution.vinafoodservice.notification.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Notification de la boîte d'envoi : type, destinataire, statut, tentatives, motif du dernier échec (ou null). */
public record NotificationReponse(UUID id, String type, String destinataire, String statut, int tentatives, String motif, Instant preparee) {
}

package ca.vinaitsolution.vinafoodservice.notification.api.dto;

import java.util.List;
import java.util.Map;

/** Destinataires désignés par type et types proposés par la plateforme. */
public record DestinatairesReponse(Map<String, List<String>> destinataires, List<String> types) {
}

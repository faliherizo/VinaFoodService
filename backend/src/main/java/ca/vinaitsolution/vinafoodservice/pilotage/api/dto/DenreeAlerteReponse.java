package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/** Denrée proposée pour un niveau critique : identifiant, nom, unité principale. */
public record DenreeAlerteReponse(UUID id, String nom, UUID unitePrincipaleId) {
}

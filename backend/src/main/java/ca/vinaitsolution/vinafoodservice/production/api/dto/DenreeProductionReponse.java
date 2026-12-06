package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.util.UUID;

/** Denrée proposée pour une perte, avec son unité principale (unité de la quantité perdue). */
public record DenreeProductionReponse(UUID id, String nom, UUID unitePrincipaleId) {
}

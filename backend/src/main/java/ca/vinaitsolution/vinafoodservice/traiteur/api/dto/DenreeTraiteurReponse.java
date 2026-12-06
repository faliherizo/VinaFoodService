package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.util.UUID;

/** Denrée active du catalogue, proposable dans son unité principale. */
public record DenreeTraiteurReponse(UUID id, String nom, UUID unitePrincipaleId) {
}

package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;
import java.util.UUID;

/** Denrée proposée pour un ingrédient, avec les unités dans lesquelles elle se saisit (l'unité principale d'abord). */
public record DenreeProposeeReponse(UUID id, String code, String nom, UUID unitePrincipaleId, List<UUID> unites) {
}

package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Mets en cause dans une recommandation : recette et nom. */
public record MetsRecommandeReponse(UUID recetteId, String nom) {
}

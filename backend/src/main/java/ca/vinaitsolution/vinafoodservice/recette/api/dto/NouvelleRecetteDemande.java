package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Nouvelle recette : mets, type de plat, portions de base. */
public record NouvelleRecetteDemande(String nom, UUID typePlatId, Integer portionsBase) {
}

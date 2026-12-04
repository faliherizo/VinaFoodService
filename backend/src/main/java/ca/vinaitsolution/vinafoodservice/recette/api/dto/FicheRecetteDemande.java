package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Fiche d'une recette : mets et type de plat. */
public record FicheRecetteDemande(String nom, UUID typePlatId) {
}

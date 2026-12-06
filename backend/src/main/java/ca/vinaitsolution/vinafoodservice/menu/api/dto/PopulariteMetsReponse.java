package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Mets d'un repas du cycle : son type de plat (nul : inconnu) et sa popularité prévue en pourcentage (nulle : non estimée). */
public record PopulariteMetsReponse(UUID recetteId, UUID typePlatId, BigDecimal popularite) {
}

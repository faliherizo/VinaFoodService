package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Part d'une recette dans un besoin : portions prévues et quantité de la denrée (unité principale). */
public record ContributionReponse(UUID recetteId, String recette, BigDecimal portions, BigDecimal quantite) {
}

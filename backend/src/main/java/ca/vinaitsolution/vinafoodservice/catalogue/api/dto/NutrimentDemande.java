package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;

/** Nutriment déclaré (nom de l'étiquette nutritionnelle) et sa quantité. */
public record NutrimentDemande(String nutriment, BigDecimal quantite) {
}

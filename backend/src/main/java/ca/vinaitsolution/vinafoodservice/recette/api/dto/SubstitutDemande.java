package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Substitut d'une composante (EF-02) : une denrée de la même catégorie, sa quantité pour les portions de base et son unité. */
public record SubstitutDemande(UUID denreeId, BigDecimal quantite, UUID uniteId) {
}

package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Ingrédient mis à l'échelle : ligne effective (denrée retenue, EF-02), catégorie de la denrée, quantité à produire et, si
 * convertible, en unité principale ; pour une composante substituable, ses choix possibles (la denrée prévue d'abord), vide sinon.
 */
public record IngredientReponse(int rang, UUID denreeId, String code, String nom, UUID categorieId, BigDecimal quantite, UUID uniteId,
                                String precision, BigDecimal quantiteAProduire, QuantiteReponse enUnitePrincipale,
                                boolean conversionAbsente, List<ComposanteReponse> composantes) {
}

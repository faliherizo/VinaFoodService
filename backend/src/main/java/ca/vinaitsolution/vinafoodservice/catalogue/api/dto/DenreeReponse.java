package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;
import java.util.UUID;

/** Fiche d'une denrée et sa version (ADR 0040) ; {@code valeursNutritives} nulle tant qu'elles ne sont pas saisies. */
public record DenreeReponse(UUID id, String code, String nom, UUID categorieId, UUID unitePrincipaleId, boolean estActive, long version,
                            List<AllergeneDenreeReponse> allergenes, ValeursNutritivesReponse valeursNutritives,
                            List<ConversionReponse> conversions, List<ArticleReponse> articles) {
}

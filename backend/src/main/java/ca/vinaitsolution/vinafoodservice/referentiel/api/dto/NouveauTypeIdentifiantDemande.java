package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.util.Map;

/** Corps de {@code POST /api/v1/referentiels/types-identifiant}. Seuls ces champs sont lus (API3 : propriétés explicites). */
public record NouveauTypeIdentifiantDemande(String code, Map<String, String> libelles, String portee,
                                            String algorithmeValidation, String parametreValidation,
                                            String sensibilite, Integer caracteresVisibles, Boolean estUnique,
                                            Boolean exigeMotifDemasquage) {
}

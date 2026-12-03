package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.util.Map;
import java.util.UUID;

/** Type d'identifiant pour la console d'administration et les formulaires de saisie. */
public record TypeIdentifiantReponse(UUID id, String code, Map<String, String> libelles, String portee,
                                     String algorithmeValidation, String parametreValidation, String sensibilite,
                                     int caracteresVisibles, boolean estUnique, boolean exigeMotifDemasquage,
                                     boolean estActif, String justificationActivation) {
}

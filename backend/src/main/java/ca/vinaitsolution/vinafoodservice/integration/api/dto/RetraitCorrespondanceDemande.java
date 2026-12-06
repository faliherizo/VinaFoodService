package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Correspondance à retirer (VF-27) : type et code du système comptable, en paramètres de la requête (un code peut contenir « / »). */
public record RetraitCorrespondanceDemande(String type, String code) {
}

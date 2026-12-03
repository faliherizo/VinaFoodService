package ca.vinaitsolution.vinafoodservice.audit.api.dto;

/** Écart d'une version avec la précédente : chemin, nature (AJOUT, RETRAIT, MODIFICATION), valeurs avant et après. */
public record EcartReponse(String chemin, String nature, String avant, String apres) {
}

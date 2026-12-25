package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/** Avenant établi : son numéro (1, 2, …) ; la nouvelle version de la commande est en {@code ETag} (VF-92). */
public record AvenantEtabliReponse(int numero) {
}

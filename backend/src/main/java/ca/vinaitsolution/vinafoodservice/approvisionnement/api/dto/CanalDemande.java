package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/** Canal d'envoi d'un fournisseur : adresse de courriel avisée de chaque bon émis (vide : portail seulement). */
public record CanalDemande(String courriel) {
}

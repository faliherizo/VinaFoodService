package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;


/** Nouveaux paramètres : seuil d'écart (1 à 100 %), comptage à l'aveugle. */
public record ParametresInventaireDemande(Integer seuilEcart, Boolean comptageAveugle) {
}

package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;


/** Nouveaux paramètres : seuil d'écart (1 à 100 %), comptage à l'aveugle, délai d'échéance (1 à 90 jours ; 3 sans valeur). */
public record ParametresInventaireDemande(Integer seuilEcart, Boolean comptageAveugle, Integer delaiEcheanceJours) {
}

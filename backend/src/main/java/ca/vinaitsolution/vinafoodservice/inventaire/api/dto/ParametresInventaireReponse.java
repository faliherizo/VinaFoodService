package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;


/** Paramètres de l'inventaire et leur version (ETag). */
public record ParametresInventaireReponse(int seuilEcart, boolean comptageAveugle, int delaiEcheanceJours, long version) {
}

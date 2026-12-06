package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;


/** Paramètres de l'inventaire du tenant et leur version (0 : jamais enregistrés, valeurs par défaut). */
public record ParametresInventaireVue(int seuilEcart, boolean comptageAveugle, int delaiEcheanceJours, long version) {
}

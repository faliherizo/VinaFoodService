package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

/** Paramètres du service de traiteur du tenant (délai minimal, avis au résident par courriel) et leur version (ADR 0040). */
public record ParametresTraiteurVue(int delaiMinimalHeures, boolean avisCourrielResident, long version) {
}

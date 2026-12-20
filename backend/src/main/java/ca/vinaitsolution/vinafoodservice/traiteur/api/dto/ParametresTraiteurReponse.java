package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

/** Paramètres du service de traiteur du tenant (délai minimal, avis au résident par courriel) et leur version (ETag). */
public record ParametresTraiteurReponse(int delaiMinimalHeures, boolean avisCourrielResident, long version) {
}

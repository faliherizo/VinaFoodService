package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

/** Paramètres du service de traiteur du tenant et leur version (ETag). */
public record ParametresTraiteurReponse(int delaiMinimalHeures, long version) {
}

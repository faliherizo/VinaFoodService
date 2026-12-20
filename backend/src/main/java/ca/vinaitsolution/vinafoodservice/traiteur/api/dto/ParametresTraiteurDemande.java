package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

/**
 * Délai minimal entre la demande et le service, en heures (0 à 720), et activation de l'avis au résident par courriel (absent : non,
 * ADR 0171).
 */
public record ParametresTraiteurDemande(Integer delaiMinimalHeures, Boolean avisCourrielResident) {
}

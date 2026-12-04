package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

/** Inscription d'une organisation partenaire ; {@code nature} vaut PRESTATAIRE ou FOURNISSEUR. */
public record NouveauPartenaireDemande(String code, String nom, String nature, String numeroExterne) {
}

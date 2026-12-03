package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement;

/** Forme stockée (JSONB) du fournisseur d'identité ; absente des documents antérieurs à MT-12 b, la visibilité vaut faux. */
public record FournisseurIdentiteEnregistrement(String emetteur, String adresseCles, String clientId, String audience, String etendue,
                                          String revendicationSujet, boolean estActif,
                                                boolean estVisibleAuChoix) {
}

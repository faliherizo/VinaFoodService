package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

/** Valeurs saisies ; {@code estVisibleAuChoix} absent : l'organisation reste masquée de la liste (MT-12 b, règle 7). */
public record FournisseurIdentiteDemande(String emetteur, String adresseCles, String clientId, String audience, String etendue,
                                         String revendicationSujet, boolean estActif,
                                         Boolean estVisibleAuChoix) {
}

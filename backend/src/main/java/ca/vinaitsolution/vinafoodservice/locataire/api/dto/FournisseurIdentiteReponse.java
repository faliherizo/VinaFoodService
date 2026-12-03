package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

/** Fournisseur d'un tenant ; {@code fournisseur} nul tant que l'éditeur n'en a pas défini. */
public record FournisseurIdentiteReponse(Reglage fournisseur) {

    /** Valeurs définies par l'éditeur. */
    public record Reglage(String emetteur, String adresseCles, String clientId, String audience, String etendue,
                          String revendicationSujet, boolean estActif,
                          boolean estVisibleAuChoix) {
    }
}

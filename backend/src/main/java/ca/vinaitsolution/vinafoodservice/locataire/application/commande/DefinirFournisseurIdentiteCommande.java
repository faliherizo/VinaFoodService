package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Définit le fournisseur d'identité d'un tenant (remplace le précédent). */
public record DefinirFournisseurIdentiteCommande(LocataireId locataire, Saisie saisie) {

    /** Valeurs saisies par l'éditeur, non vérifiées. */
    public record Saisie(String emetteur, String adresseCles, String clientId, String audience, String etendue,
                         String revendicationSujet, boolean estActif, boolean estVisibleAuChoix) {
    }
}

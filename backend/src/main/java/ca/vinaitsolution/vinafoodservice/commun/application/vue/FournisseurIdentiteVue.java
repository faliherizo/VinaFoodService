package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Fournisseur d'identité actif d'un tenant (MT-12 a, ADR 0036), tel que la validation des jetons et la connexion en ont besoin. */
public record FournisseurIdentiteVue(LocataireId locataire, String emetteur, String clientId, String audience, String adresseCles,
                                     String revendicationSujet, String etendue) {
}

package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

/** Ce qu'une personne non connectée apprend d'une organisation dont elle connaît le code : son nom et où se connecter. */
public record OrganisationVue(String code, String nom, String emetteur, String clientId, String etendue) {
}

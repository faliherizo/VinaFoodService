package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

/** Avenant établi (VF-92) : son numéro et la version enregistrée de la commande ({@code ETag}). */
public record AvenantEtabliVue(int numero, long version) {
}

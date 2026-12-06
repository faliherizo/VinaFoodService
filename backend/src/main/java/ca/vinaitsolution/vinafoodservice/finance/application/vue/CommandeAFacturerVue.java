package ca.vinaitsolution.vinafoodservice.finance.application.vue;

/** Commande envoyée à facturer, avec le nom de son fournisseur et de son site, pour préremplir la saisie d'une facture. */
public record CommandeAFacturerVue(CommandeFactureeVue commande, String fournisseurNom, String siteNom) {
}

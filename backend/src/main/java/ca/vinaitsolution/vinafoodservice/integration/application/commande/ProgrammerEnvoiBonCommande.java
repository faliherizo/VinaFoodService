package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;

/** Bon validé à programmer dans la boîte d'envoi par API (EF-37). */
public record ProgrammerEnvoiBonCommande(LocataireId locataire, BonAEnvoyerVue bon) {
}

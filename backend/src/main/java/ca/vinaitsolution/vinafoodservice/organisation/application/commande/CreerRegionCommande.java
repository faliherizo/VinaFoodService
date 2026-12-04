package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Nouvelle région du tenant. */
public record CreerRegionCommande(LocataireId locataire, String code, String nom) {
}

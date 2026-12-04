package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Nouveau contingent du tenant : nom et effectif, tels que reçus. */
public record CreerContingentCommande(LocataireId locataire, String nom, Integer effectif) {
}

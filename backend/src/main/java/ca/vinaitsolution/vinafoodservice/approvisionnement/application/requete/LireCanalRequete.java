package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Canal d'envoi d'un fournisseur. */
public record LireCanalRequete(LocataireId locataire, FournisseurId fournisseur) {
}

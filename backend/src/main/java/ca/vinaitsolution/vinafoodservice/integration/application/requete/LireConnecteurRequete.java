package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

/** Connecteur d'un fournisseur et sa version. */
public record LireConnecteurRequete(LocataireId locataire, FournisseurId fournisseur) {
}

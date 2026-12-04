package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Retrait d'une denrée du catalogue, demandé sur la version {@code versionLue}. */
public record RetirerDenreeCommande(LocataireId locataire, DenreeId denree, VersionAgregat versionLue, Acteur auteur) {
}

package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

/** Soumission du cycle à la validation de la gestion de contrats, sur la version lue. */
public record SoumettreCycleCommande(LocataireId locataire, CycleId cycle, VersionAgregat versionLue, Acteur auteur) {
}

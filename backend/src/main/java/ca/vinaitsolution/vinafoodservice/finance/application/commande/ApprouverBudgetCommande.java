package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.UUID;

/** Approbation de la révision courante d'un budget, sur la version lue, par une autre personne que son auteur. */
public record ApprouverBudgetCommande(LocataireId locataire, UUID budget, VersionAgregat versionLue, Acteur auteur) {
}

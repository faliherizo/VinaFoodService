package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;

/** Applique (ou rejoue) un lot de reprise, sur la version du lot que la personne a lue (ADR 0040). */
public record AppliquerLotCommande(LocataireId locataire, LotRepriseId lot, VersionAgregat versionLue, Acteur auteur) {
}

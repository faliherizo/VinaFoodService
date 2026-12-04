package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Nouveau seuil de variation du tenant, sur la version lue des paramètres. */
public record RemplacerParametresTarificationCommande(LocataireId locataire, Optional<Integer> seuilVariation, VersionAgregat versionLue, Acteur auteur) {
}

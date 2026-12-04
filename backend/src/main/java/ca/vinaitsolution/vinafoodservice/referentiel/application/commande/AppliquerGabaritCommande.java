package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Applique un gabarit de référentiels à un tenant neuf (VF-00b) ; {@code gabarit} est le code configuré, consigné au journal. */
public record AppliquerGabaritCommande(LocataireId locataire, String gabarit, Acteur auteur) {
}

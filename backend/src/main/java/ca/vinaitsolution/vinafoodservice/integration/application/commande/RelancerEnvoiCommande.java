package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;

/** Relance d'un envoi de bon abandonné. */
public record RelancerEnvoiCommande(LocataireId locataire, EnvoiBonId envoi) {
}

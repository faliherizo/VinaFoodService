package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;

/** Relance d'un envoi comptable abandonné (VF-27). */
public record RelancerEnvoiComptableCommande(LocataireId locataire, EnvoiComptableId envoi) {
}

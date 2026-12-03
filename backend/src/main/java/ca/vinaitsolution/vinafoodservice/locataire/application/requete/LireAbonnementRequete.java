package ca.vinaitsolution.vinafoodservice.locataire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Abonnement d'un tenant (MT-10 b, CA-5). */
public record LireAbonnementRequete(LocataireId locataire) {
}

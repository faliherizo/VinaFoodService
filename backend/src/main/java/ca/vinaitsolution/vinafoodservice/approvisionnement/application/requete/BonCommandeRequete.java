package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Bon d'une commande envoyée, dans une langue de la plateforme (fr-CA par défaut, ou en-CA). */
public record BonCommandeRequete(LocataireId locataire, CommandeId commande, String langue) {
}

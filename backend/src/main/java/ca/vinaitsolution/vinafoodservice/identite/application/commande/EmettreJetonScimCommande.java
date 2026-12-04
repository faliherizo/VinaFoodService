package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Émet le jeton SCIM du tenant, qui remplace le précédent (ADR 0111). Journalisée, jamais le secret. */
public record EmettreJetonScimCommande(LocataireId locataire) {
}

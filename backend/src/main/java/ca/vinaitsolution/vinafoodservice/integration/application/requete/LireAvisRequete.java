package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;

/** Avis de livraison et sa comparaison à la commande. */
public record LireAvisRequete(LocataireId locataire, AvisLivraisonId avis) {
}

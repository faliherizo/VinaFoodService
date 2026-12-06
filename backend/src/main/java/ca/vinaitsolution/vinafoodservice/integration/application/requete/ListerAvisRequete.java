package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Avis de livraison visibles, d'une commande ou de toutes. */
public record ListerAvisRequete(LocataireId locataire, Optional<String> numeroCommande, Pagination pagination) {
}

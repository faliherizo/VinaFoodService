package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Page des avis de livraison, filtrée au besoin sur le numéro de la commande annoncée. */
public record PageAvisLivraisonDemande(String commande, Integer page, Integer taille) {
}

package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Avis de livraison reçu d'un fournisseur (EF-41) : numéro, fournisseur, commande rattachée, réception et nombre de lignes. */
public record AvisLivraisonReponse(UUID id, String numero, UUID fournisseur, CommandeAvisLivraisonReponse commande, Instant recuLe,
                                   int lignes) {

    /** Commande annoncée par l'avis : identifiant, numéro et site. */
    public record CommandeAvisLivraisonReponse(UUID id, String numero, UUID site) {
    }
}

package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/** Accusé de réception d'un avis de livraison : identifiant, conformité, nombre d'écarts, et s'il avait déjà été reçu (rejeu). */
public record AvisLivraisonRecuReponse(UUID id, boolean conforme, int ecarts, boolean dejaRecu) {
}

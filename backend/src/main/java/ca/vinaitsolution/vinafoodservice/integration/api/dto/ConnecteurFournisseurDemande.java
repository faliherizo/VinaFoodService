package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/**
 * Réglage d'un connecteur : stratégie, adresse de base https (pour une stratégie réseau), nom de référence du secret dans le
 * gestionnaire de secrets (jamais le secret lui-même), échanges assurés ({@code PRIX}, {@code BONS}, {@code AVIS}), fréquence de
 * tirage en heures (0 : à la demande) et activation.
 */
public record ConnecteurFournisseurDemande(String protocole, String adresse, String secret, List<String> capacites,
                                           Integer frequenceHeures, boolean actif) {
}

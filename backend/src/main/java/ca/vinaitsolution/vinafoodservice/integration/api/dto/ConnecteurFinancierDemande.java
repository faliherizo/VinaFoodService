package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/**
 * Réglage du connecteur financier (VF-27) : stratégie, adresse de base https de l'API comptable et adresse du serveur de jetons OAuth 2.0
 * (pour une stratégie réseau), nom de référence du secret client dans le gestionnaire de secrets (jamais le secret), échanges assurés
 * ({@code BUDGETS}, {@code FACTURES}, {@code PAIEMENTS}, {@code ENGAGEMENTS}, {@code DEMANDES}), fréquences de chargement en heures
 * (0 : à la demande) et activation.
 */
public record ConnecteurFinancierDemande(String protocole, String adresse, String jeton, String secret, List<String> capacites,
                                         Integer frequenceBudgetsHeures, Integer frequenceFacturesHeures, boolean actif) {
}

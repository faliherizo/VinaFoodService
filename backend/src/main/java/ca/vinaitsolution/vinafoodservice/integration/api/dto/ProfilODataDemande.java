package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.Map;

/**
 * Profil OData du connecteur comptable (VF-47, ADR 0175) : nom distant de chaque collection ({@code BUDGETS}, {@code FACTURES},
 * {@code LIGNES_FACTURE}, {@code PAIEMENTS}, {@code ENGAGEMENTS}, {@code DEMANDES}) et de chaque champ logique (par son code), champ du
 * filtre incrémental et envoi du secret au point de jeton ({@code BASIC} ou {@code CORPS}). Chaque nom est un identifiant OData simple.
 */
public record ProfilODataDemande(Map<String, String> collections, Map<String, String> champs, String filtreIncremental,
                                 String envoiSecret) {
}

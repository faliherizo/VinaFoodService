package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Entrée du journal d'échanges, résumée sans secret ni donnée personnelle : type ({@code PRIX}, {@code BON}, {@code AVIS},
 * {@code TEST}), résultat ({@code SUCCES}, {@code ECHEC}, {@code REFUSE}), instant, durée, volume, lignes en quarantaine, code d'erreur
 * et référence métier (numéro de commande ou d'avis).
 */
public record EchangeFournisseurReponse(UUID id, UUID fournisseur, String type, String resultat, Instant le, long dureeMillisecondes,
                                        int volume, int quarantaine, String code, String reference) {
}

package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Écriture en vigueur du registre des pertes (EF-46, EF-50). {@code uniteId} est nul pour un mets (portions) ; {@code valeur} est
 * nulle si elle ne se calcule pas (denrée) ou si le lecteur ne lit pas les coûts du site ; {@code correction} est nulle pour une
 * écriture d'origine.
 */
public record PerteReponse(UUID id, LocalDate jour, UUID typeRepasId, ObjetPerteReponse objet, BigDecimal quantite, UUID uniteId, UUID categorieId,
                           UUID causeId, UUID lieuId, String commentaire, BigDecimal valeur, boolean valeurPartielle,
                           boolean depassementConfirme, Correction correction, Instant saisieLe) {

    /** {@code METS} ou {@code DENREE}, identifiant et nom au moment de l'écriture. */
    public record ObjetPerteReponse(String nature, UUID id, String nom) {
    }

    /** La perte corrigée par cette écriture, et le motif. */
    public record Correction(UUID perteId, String motif) {
    }
}

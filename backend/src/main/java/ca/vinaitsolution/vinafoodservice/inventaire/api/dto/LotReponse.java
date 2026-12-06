package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Lot d'un site (EF-34) : denrée, unité principale, numéro du fournisseur, quantité restante, péremption, jour de congélation, lieu,
 * échéance ({@code DEPASSEE}, {@code PROCHE} ou {@code null}).
 */
public record LotReponse(UUID id, UUID denreeId, String code, String nom, UUID uniteId, String numero, BigDecimal quantiteRestante,
                         LocalDate peremption, LocalDate congeleLe, LieuLotReponse lieu, String echeance) {
}

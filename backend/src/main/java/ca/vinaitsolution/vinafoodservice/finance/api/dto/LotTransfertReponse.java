package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Lot d'une denrée (VF-58) : identifiant, numéro du fournisseur, péremption et jour de congélation ({@code null} s'ils manquent) et
 * quantité — restante au site émetteur, ou part de la ligne d'un transfert.
 */
public record LotTransfertReponse(UUID lotId, String numero, LocalDate peremption, LocalDate congeleLe, BigDecimal quantite) {
}

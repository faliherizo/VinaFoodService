package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Contrôle d'une semaine ISO : bornes, indicateurs sur toute la semaine filtrée, page des lignes contrôlées. */
public record ControleHebdomadaireReponse(String semaine, LocalDate du, LocalDate au, IndicateursControleReponse indicateurs,
                                          PageReponse<LigneControleeReponse> lignes) {

    /** Factures contrôlées, lignes en écart et montant en écart (somme des valeurs absolues). */
    public record IndicateursControleReponse(long facturesControlees, long lignesEnEcart, BigDecimal montantEnEcart) {
    }
}

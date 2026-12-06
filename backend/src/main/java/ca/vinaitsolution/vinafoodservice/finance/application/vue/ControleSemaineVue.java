package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Contrôle hebdomadaire des prix facturés (EF-43 ; maquette 17) : la semaine ISO et ses bornes, les indicateurs de toute la semaine
 * filtrée et une page de lignes contrôlées.
 */
public record ControleSemaineVue(Semaine semaine, Indicateurs indicateurs, Page<LigneControleeVue> lignes) {

    /** Semaine {@code AAAA-Wss}, du lundi au dimanche. */
    public record Semaine(String code, LocalDate du, LocalDate au) {
    }

    /** Factures dont la réception est attestée, lignes en écart et somme des écarts en valeur absolue. */
    public record Indicateurs(long facturesControlees, long lignesEnEcart, BigDecimal montantEnEcart) {
    }
}

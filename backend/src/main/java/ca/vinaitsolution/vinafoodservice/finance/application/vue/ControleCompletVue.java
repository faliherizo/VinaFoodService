package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.List;

/**
 * Contrôle entier d'une semaine filtrée, sans pagination (export, VF-41) : semaine, indicateurs de toute la semaine et toutes ses lignes
 * retenues, dans l'ordre de l'écran. Bornée par le contrôle lui-même : au plus 300 factures.
 */
public record ControleCompletVue(ControleSemaineVue.Semaine semaine, ControleSemaineVue.Indicateurs indicateurs, List<LigneControleeVue> lignes) {

    public ControleCompletVue {
        lignes = List.copyOf(lignes);
    }
}

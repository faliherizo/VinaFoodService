package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;

import java.util.List;

/**
 * Fichiers CSV de la reprise dans la langue demandée (fr-CA, en-CA) : gabarit (en-tête seul) et rapport d'erreurs. Aucune cellule
 * ne peut s'y lire comme une formule de tableur.
 */
public interface RenduReprise {

    FichierRepriseVue gabarit(GabaritRepriseVue gabarit, String langue);

    /** Rapport du lot ; une colonne fautive s'écrit selon {@code colonnes} dans la langue demandée, sinon telle que nommée. */
    FichierRepriseVue rapport(RapportLotVue rapport, List<ColonneRepriseVue> colonnes, String langue);
}

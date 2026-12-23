package ca.vinaitsolution.vinafoodservice.incident.application.vue;

import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;

/**
 * Règles de détection appliquées au tenant (ADR 0196), fenêtres en minutes, leur version (ADR 0040) et si ce sont celles de la
 * plateforme (aucun choix du tenant).
 */
public record SeuilsVue(RegleVue echecsAuthentification, RegleVue exports, long version, boolean estParDefaut) {

    /** Seuil et fenêtre d'une règle. */
    public record RegleVue(int seuil, long fenetreMinutes) {

        static RegleVue de(RegleDetection regle) {
            return new RegleVue(regle.seuil(), regle.fenetre().toMinutes());
        }
    }

    public static SeuilsVue de(ParametresDetection.Reglages reglages, long version, boolean estParDefaut) {
        return new SeuilsVue(RegleVue.de(reglages.echecsAuthentification()), RegleVue.de(reglages.exports()), version, estParDefaut);
    }
}

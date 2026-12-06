package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;

import java.util.Map;
import java.util.Objects;

/**
 * Besoins expliqués d'un site (EF-36, ADR 0104) : le rapport du domaine, la stratégie de prévision des présences (et si des types
 * de repas sont désignés pour elle), le nom des recettes servies qui contribuent aux besoins, et si le stock est tenu (VF-11).
 */
public record BesoinsVue(RapportBesoins rapport, Prevision prevision, Map<RecetteId, String> recettes, boolean stockTenu) {

    /** Stratégie de prévision du tenant ; {@code estDesigne} faux sans type de repas désigné. */
    public record Prevision(String strategie, boolean estDesigne) {

        public Prevision {
            Objects.requireNonNull(strategie, "strategie");
        }
    }

    public BesoinsVue {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(prevision, "prevision");
        recettes = Map.copyOf(recettes);
    }
}

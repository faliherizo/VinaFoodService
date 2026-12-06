package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;

import java.util.Objects;

/**
 * Ce que lisent les recommandations hors du cycle (VF-19) : le bottin (compositions), la production (surplus, portions servies), les
 * contrôles par les règles actives, et le chiffrage (coûts, lus seulement avec la permission de lire les coûts du site).
 */
public record SourcesRecommandation(CompositionsMenu compositions, Production production, Controles controles, Chiffrage chiffrage) {

    /** Surplus réemployables et portions servies, lus de la production. */
    public record Production(SurplusMenu surplus, PortionsServiesMenu portions) {

        public Production {
            Objects.requireNonNull(surplus, "surplus");
            Objects.requireNonNull(portions, "portions");
        }
    }

    /** Coûts des mets et portée de la personne. */
    public record Chiffrage(CoutsMenu couts, PorteeUtilisateur portee) {

        public Chiffrage {
            Objects.requireNonNull(couts, "couts");
            Objects.requireNonNull(portee, "portee");
        }
    }

    public SourcesRecommandation {
        Objects.requireNonNull(compositions, "compositions");
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(controles, "controles");
        Objects.requireNonNull(chiffrage, "chiffrage");
    }
}

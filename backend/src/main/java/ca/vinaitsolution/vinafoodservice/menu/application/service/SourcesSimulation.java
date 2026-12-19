package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PertesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PresencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.StocksMenu;

import java.util.Objects;

/**
 * Ce que lit une simulation hors du cycle (VF-20, ADR 0151, 0152, 0170) : le chiffrage des mets (coût de revient), les présences
 * prévues, les contingents présents et la popularité observée (prévision), les types de plat des mets (bottin), le stock théorique (inventaire) et la production observée (pertes), et la portée de la
 * personne qui décide si les montants sont visibles.
 */
public record SourcesSimulation(ChiffragesMenu chiffrages, Previsions previsions, Production production, PorteeUtilisateur portee) {

    /**
     * Présences prévues, contingents présents, popularité observée des repas et types de plat des mets (répartition, ADR 0170).
     */
    public record Previsions(PresencesMenu presences, RotationsSite rotations, PopularitesMenu popularites, MetsMenu mets) {

        public Previsions {
            Objects.requireNonNull(presences, "presences");
            Objects.requireNonNull(rotations, "rotations");
            Objects.requireNonNull(popularites, "popularites");
            Objects.requireNonNull(mets, "mets");
        }
    }

    /** Stock théorique et production observée. */
    public record Production(StocksMenu stocks, PertesMenu pertes) {

        public Production {
            Objects.requireNonNull(stocks, "stocks");
            Objects.requireNonNull(pertes, "pertes");
        }
    }

    public SourcesSimulation {
        Objects.requireNonNull(chiffrages, "chiffrages");
        Objects.requireNonNull(previsions, "previsions");
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(portee, "portee");
    }
}

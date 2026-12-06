package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PertesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PresencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.StocksMenu;

import java.util.Objects;

/**
 * Ce que lit une simulation hors du cycle (VF-20, ADR 0151, 0152) : le chiffrage des mets (coût de revient), les présences prévues et
 * les contingents présents (prévision), le stock théorique (inventaire) et la production observée (pertes), et la portée de la
 * personne qui décide si les montants sont visibles.
 */
public record SourcesSimulation(ChiffragesMenu chiffrages, Previsions previsions, Production production, PorteeUtilisateur portee) {

    /** Présences prévues et contingents présents. */
    public record Previsions(PresencesMenu presences, RotationsSite rotations) {

        public Previsions {
            Objects.requireNonNull(presences, "presences");
            Objects.requireNonNull(rotations, "rotations");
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

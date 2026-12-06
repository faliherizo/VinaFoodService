package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Coût par portion de recettes à un site, version en vigueur à un jour et prix à un autre (couche anticorruption vers le coût de
 * revient, ADR 0128) ; une recette sans version en vigueur ce jour-là est absente. Aucune borne pour l'appelant : l'adaptateur lit
 * par lots.
 */
public interface CoutsPilotage {

    /** Site, jour de la version, jour des prix et recettes à chiffrer. */
    record Demande(UUID site, LocalDate jourVersion, LocalDate jourPrix, Set<UUID> recettes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jourVersion, "jourVersion");
            Objects.requireNonNull(jourPrix, "jourPrix");
            recettes = Set.copyOf(recettes);
        }
    }

    Map<UUID, CoutUnitaire> couts(LocataireId locataire, Demande demande);
}

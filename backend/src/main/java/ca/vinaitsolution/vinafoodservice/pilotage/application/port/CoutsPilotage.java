package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coût par portion de recettes à chaque site, version en vigueur à un jour et prix à un autre (couche anticorruption vers le coût de
 * revient, ADR 0128), lu pour tous les sites en une fois (VF-81, ADR 0163) ; une recette sans version en vigueur ce jour-là est
 * absente. Aucune borne pour l'appelant : l'adaptateur lit par lots.
 */
public interface CoutsPilotage {

    /** Jour de la version, jour des prix et recettes à chiffrer à chaque site. */
    record Demande(LocalDate jourVersion, LocalDate jourPrix, Map<UUID, Set<UUID>> recettes) {

        public Demande {
            Objects.requireNonNull(jourVersion, "jourVersion");
            Objects.requireNonNull(jourPrix, "jourPrix");
            recettes = recettes.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                    entree -> Set.copyOf(entree.getValue())));
        }
    }

    /** Coûts par site puis par recette ; un site sans coût est absent ou vide. */
    Map<UUID, Map<UUID, CoutUnitaire>> couts(LocataireId locataire, Demande demande);
}

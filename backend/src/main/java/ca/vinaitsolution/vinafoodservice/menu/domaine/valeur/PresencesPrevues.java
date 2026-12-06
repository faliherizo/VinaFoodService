package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Présences prévues de la période (VF-16) : par repas daté, et l'effectif de chaque contingent présent chaque jour (VF-07) ; un
 * repas sans prévision compte zéro personne.
 */
public record PresencesPrevues(Map<RepasPrevu, Integer> repas, Map<LocalDate, Map<UUID, Integer>> contingents) {

    public static final PresencesPrevues AUCUNE = new PresencesPrevues(Map.of(), Map.of());

    public PresencesPrevues {
        repas = Map.copyOf(repas);
        contingents = contingents.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                entree -> Map.copyOf(entree.getValue())));
    }

    /** Un repas à une date : ce que la prévision chiffre. */
    public record RepasPrevu(LocalDate date, TypeRepasId typeRepas) {

        public RepasPrevu {
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(typeRepas, "typeRepas");
        }
    }

    /** Présences prévues du repas ; vide s'il n'a aucune prévision. */
    public Optional<Integer> du(RepasDate repasDate) {
        return Optional.ofNullable(repas.get(new RepasPrevu(repasDate.date(), repasDate.repas().typeRepas())));
    }

    /** Effectifs des contingents présents à cette date. */
    public Map<UUID, Integer> effectifs(LocalDate date) {
        return contingents.getOrDefault(date, Map.of());
    }
}

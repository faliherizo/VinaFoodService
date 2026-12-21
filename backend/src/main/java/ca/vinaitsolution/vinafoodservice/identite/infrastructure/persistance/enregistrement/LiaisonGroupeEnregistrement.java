package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Cible (membre ou rôle) d'un groupe provisionné, lue pour toute une page de groupes à la fois. */
public record LiaisonGroupeEnregistrement(UUID groupeId, UUID cibleId) {

    /** Cibles de chaque groupe, dans l'ordre de la base ; un groupe sans cible est absent. */
    public static Map<UUID, List<UUID>> parGroupe(List<LiaisonGroupeEnregistrement> liaisons) {
        return liaisons.stream().collect(Collectors.groupingBy(LiaisonGroupeEnregistrement::groupeId,
                Collectors.mapping(LiaisonGroupeEnregistrement::cibleId, Collectors.toList())));
    }
}

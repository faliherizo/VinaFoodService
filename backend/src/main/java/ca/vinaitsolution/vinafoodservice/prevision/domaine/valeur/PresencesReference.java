package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.List;
import java.util.Set;

/**
 * Contingents présents sur le site au jour de référence : leurs identifiants (critère de filtre), leurs noms et les rotations de
 * leurs cédules (« 14-7 »), publiés comme facteurs.
 */
public record PresencesReference(Set<ContingentId> contingents, List<String> noms, List<String> cedules) {

    public static final PresencesReference AUCUNE = new PresencesReference(Set.of(), List.of(), List.of());

    public PresencesReference {
        contingents = Set.copyOf(contingents);
        noms = List.copyOf(noms);
        cedules = List.copyOf(cedules);
    }
}

package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Trace du journal des saisies telle que le lecteur la voit (EF-62) : l'auteur nommé s'il est autorisé à l'identifier, sinon réduit
 * aux rôles qu'il porte.
 */
public record TraceSaisieVue(TraceSaisie trace, Optional<String> nomAuteur, List<String> rolesAuteur) {

    public TraceSaisieVue {
        Objects.requireNonNull(trace, "trace");
        Objects.requireNonNull(nomAuteur, "nomAuteur");
        rolesAuteur = List.copyOf(rolesAuteur);
    }
}

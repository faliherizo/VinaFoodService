package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.util.List;
import java.util.Optional;

/** Version d'un objet et ses écarts avec la version précédente (aucun pour la première). */
public record VersionJournalVue(EntreeJournalVue entree, List<Ecart> ecarts) {

    /** Écart sur un chemin du contenu : AJOUT, RETRAIT ou MODIFICATION. */
    public record Ecart(String chemin, String nature, Optional<String> avant, Optional<String> apres) {
    }

    public VersionJournalVue {
        ecarts = List.copyOf(ecarts);
    }
}

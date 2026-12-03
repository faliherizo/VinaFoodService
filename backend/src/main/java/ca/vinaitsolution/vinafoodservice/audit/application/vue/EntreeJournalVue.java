package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.time.Instant;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/** Entrée du journal de configuration telle que lue : champs, contenu aplati et chaînage. */
public record EntreeJournalVue(long rang, Instant horodatage, String acteur, String domaine, String objet, int version,
                               SortedMap<String, String> contenu, Chainage chainage) {

    /** Empreinte précédente et empreinte de l'entrée. */
    public record Chainage(String precedente, String empreinte) {
    }

    public EntreeJournalVue {
        contenu = Collections.unmodifiableSortedMap(new TreeMap<>(contenu));
    }
}

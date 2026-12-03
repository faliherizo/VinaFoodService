package ca.vinaitsolution.vinafoodservice.audit.domaine.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeSet;

/** Différence entre deux contenus aplatis d'un même objet (MT-05, règle 4) : chemins ajoutés, retirés ou modifiés, triés. */
public final class Differences {

    /** Nature d'un écart. */
    public enum Nature {
        AJOUT,
        RETRAIT,
        MODIFICATION
    }

    /** Écart sur un chemin : valeur avant (absente pour un ajout) et après (absente pour un retrait). */
    public record Ecart(String chemin, Nature nature, Optional<String> avant, Optional<String> apres) {
    }

    private Differences() {
    }

    public static List<Ecart> entre(SortedMap<String, String> avant, SortedMap<String, String> apres) {
        TreeSet<String> chemins = new TreeSet<>(avant.keySet());
        chemins.addAll(apres.keySet());
        return chemins.stream().filter(chemin -> !Objects.equals(avant.get(chemin), apres.get(chemin)))
                .map(chemin -> ecart(chemin, avant, apres)).toList();
    }

    private static Ecart ecart(String chemin, Map<String, String> avant, Map<String, String> apres) {
        Optional<String> ancienne = Optional.ofNullable(avant.get(chemin));
        Optional<String> nouvelle = Optional.ofNullable(apres.get(chemin));
        Nature nature = ancienne.isEmpty() ? Nature.AJOUT : nouvelle.isEmpty() ? Nature.RETRAIT : Nature.MODIFICATION;
        return new Ecart(chemin, nature, ancienne, nouvelle);
    }
}

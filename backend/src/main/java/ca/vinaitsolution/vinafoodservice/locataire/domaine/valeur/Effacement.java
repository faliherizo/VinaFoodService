package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Effacement exécuté : approbateur, moment, lignes détruites par table (ordre alphabétique), expiration déclarée des sauvegardes. */
public record Effacement(Acteur approbateur, Instant executeeLe, Map<String, Long> decompte, Instant sauvegardesExpirentLe) {

    public Effacement {
        Objects.requireNonNull(approbateur, "approbateur");
        Objects.requireNonNull(executeeLe, "executeeLe");
        Objects.requireNonNull(sauvegardesExpirentLe, "sauvegardesExpirentLe");
        decompte = java.util.Collections.unmodifiableMap(new TreeMap<>(decompte));
    }

    public long total() {
        return decompte.values().stream().mapToLong(Long::longValue).sum();
    }
}

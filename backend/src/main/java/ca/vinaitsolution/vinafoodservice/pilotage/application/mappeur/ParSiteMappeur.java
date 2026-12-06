package ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couches anticorruption multi-sites (VF-34b, ADR 0163) : les sites passent en texte aux ports publiés, leurs lignes reviennent par
 * site ; les ports publiés ne rendent que des sites demandés, donc des clés qui sont des UUID.
 */
public final class ParSiteMappeur {

    private ParSiteMappeur() {
    }

    public static Set<String> textes(Set<UUID> sites) {
        return sites.stream().map(UUID::toString).collect(Collectors.toSet());
    }

    /** Lignes publiées par site (clé textuelle) traduites en vues de pilotage, par site (clé UUID). */
    public static <T, R> Map<UUID, List<R>> traduire(Map<String, List<T>> publiees, Function<T, R> traduction) {
        Map<UUID, List<R>> parSite = new LinkedHashMap<>();
        publiees.forEach((site, lignes) -> parSite.put(UUID.fromString(site), lignes.stream().map(traduction).toList()));
        return parSite;
    }
}

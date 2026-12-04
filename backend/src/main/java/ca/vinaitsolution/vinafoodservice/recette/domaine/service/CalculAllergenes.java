package ca.vinaitsolution.vinafoodservice.recette.domaine.service;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Allergènes d'une recette calculés à partir des denrées de ses ingrédients (EF-03, ADR 0113) : l'union de leurs allergènes,
 * {@code CONTIENT} l'emportant sur {@code TRACES}, chacun avec les denrées qui l'apportent (dans l'ordre des ingrédients). Une
 * denrée inconnue du catalogue n'apporte rien.
 */
public final class CalculAllergenes {

    private CalculAllergenes() {
    }

    public static List<AllergeneCalcule> calculer(List<DenreeId> ingredients, Map<DenreeId, Map<AllergeneId, PresenceAllergene>> catalogue) {
        Map<AllergeneId, PresenceAllergene> presences = new LinkedHashMap<>();
        Map<AllergeneId, Set<DenreeId>> sources = new LinkedHashMap<>();
        for (DenreeId denree : new LinkedHashSet<>(ingredients)) {
            catalogue.getOrDefault(denree, Map.of()).forEach((allergene, presence) -> {
                presences.merge(allergene, presence, PresenceAllergene::laPlusForte);
                sources.computeIfAbsent(allergene, cle -> new LinkedHashSet<>()).add(denree);
            });
        }
        List<AllergeneCalcule> calcules = new ArrayList<>();
        presences.forEach((allergene, presence) -> calcules.add(new AllergeneCalcule(allergene, presence,
                List.copyOf(sources.get(allergene)))));
        calcules.sort(Comparator.comparing(AllergeneCalcule::presence).thenComparing(calcule -> calcule.allergene().valeur()));
        return calcules;
    }
}

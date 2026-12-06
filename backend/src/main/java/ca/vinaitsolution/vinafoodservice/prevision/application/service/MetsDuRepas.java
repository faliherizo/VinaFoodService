package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.RecommanderQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mets d'un repas à recommander (VF-18) : ceux du menu approuvé qui sert ce repas, dans l'ordre du menu, puis ceux demandés qui n'y
 * sont pas ; chacun avec son nom et son type de plat s'il est connu du bottin.
 */
public record MetsDuRepas(boolean menuPublie, List<Ligne> lignes) {

    public MetsDuRepas {
        lignes = List.copyOf(lignes);
    }

    /** Un mets : sa recette, sa présence au menu et ce que le bottin en dit. */
    public record Ligne(RecetteId recette, boolean auMenu, Optional<MetsConnuVue> connu) {

        public Ligne {
            Objects.requireNonNull(recette, "recette");
            Objects.requireNonNull(connu, "connu");
        }
    }

    public static MetsDuRepas lire(SourcesQuantites sources, RecommanderQuantitesRequete requete, LocalDate jour) {
        Set<RecetteId> menu = sources.menus().offerts(requete.locataire(), new MetsOfferts.Repas(requete.site().valeur(), jour,
                requete.typeRepas().valeur())).stream().map(RecetteId::new).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<RecetteId> tous = new LinkedHashSet<>(menu);
        tous.addAll(requete.recettes());
        Map<RecetteId, MetsConnuVue> connus = tous.isEmpty() ? Map.of() : sources.mets().mets(requete.locataire(), tous);
        return new MetsDuRepas(!menu.isEmpty(), tous.stream().map(recette -> new Ligne(recette, menu.contains(recette),
                Optional.ofNullable(connus.get(recette)))).toList());
    }

    /** Types de plat des mets connus, offerts ensemble. */
    public Set<TypePlatId> types() {
        return lignes.stream().flatMap(ligne -> ligne.connu().stream()).map(MetsConnuVue::type).collect(Collectors.toSet());
    }

    /** Mets connus de ce type offerts au repas. */
    public int duType(TypePlatId type) {
        return (int) lignes.stream().flatMap(ligne -> ligne.connu().stream()).filter(connu -> connu.type().equals(type)).count();
    }
}

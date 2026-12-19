package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.AllergenesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.AllergeneMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuDuJourVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Composition du menu du jour d'un site (VF-42, ADR 0170) : le menu approuvé qui sert le site ce jour (`MenusPublies`), ses mets
 * actifs (nom, type de plat), leurs allergènes calculés par le bottin et les libellés des types du tenant. Les repas suivent l'ordre du
 * référentiel des types de repas ; un mets sans version active n'est pas montré.
 */
public record CompositionMenuDuJour(MenusPublies menus, MetsMenu mets, AllergenesMenu allergenes, ReferencesMenu references) {

    public CompositionMenuDuJour {
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(allergenes, "allergenes");
        Objects.requireNonNull(references, "references");
    }

    /** Le menu publié du site ce jour ; vide s'il n'y en a pas. */
    public Optional<List<MenuDuJourVue.RepasDuJour>> repas(LocataireId locataire, UUID site, LocalDate jour) {
        Optional<MenuPublieVue> publie = menus.menusApprouves(locataire, site.toString(), jour, jour).stream()
                .filter(menu -> menu.jour().equals(jour)).findFirst();
        return publie.map(menu -> composer(locataire, menu));
    }

    private List<MenuDuJourVue.RepasDuJour> composer(LocataireId locataire, MenuPublieVue menu) {
        Set<RecetteId> servis = menu.repas().stream().flatMap(repas -> repas.recettes().stream()).map(RecetteId::new)
                .collect(Collectors.toSet());
        Map<RecetteId, MetsVue> actifs = servis.isEmpty() ? Map.of() : mets.actifs(locataire, servis);
        Map<RecetteId, List<AllergeneMenuVue>> calcules = actifs.isEmpty() ? Map.of() : allergenes.allergenes(locataire, actifs.keySet());
        Map<UUID, ReferenceMenuVue> typesPlat = index(references.valeurs(locataire, ReferencesMenu.Usage.TYPES_PLAT));
        List<ReferenceMenuVue> typesRepas = references.valeurs(locataire, ReferencesMenu.Usage.TYPES_REPAS);
        Map<UUID, Integer> rangs = new HashMap<>();
        for (int rang = 0; rang < typesRepas.size(); rang++) {
            rangs.putIfAbsent(typesRepas.get(rang).id(), rang);
        }
        Map<UUID, ReferenceMenuVue> parType = index(typesRepas);
        return menu.repas().stream()
                .sorted(Comparator.comparing((MenuPublieVue.Repas repas) -> rangs.getOrDefault(repas.typeRepasId(), Integer.MAX_VALUE))
                        .thenComparing(repas -> repas.typeRepasId().toString()))
                .map(repas -> new MenuDuJourVue.RepasDuJour(repas.typeRepasId(), libelles(parType.get(repas.typeRepasId())),
                        repas.recettes().stream().map(RecetteId::new).filter(actifs::containsKey)
                                .map(recette -> mets(actifs.get(recette), typesPlat, calcules.getOrDefault(recette, List.of()))).toList()))
                .toList();
    }

    private static MenuDuJourVue.MetsDuJour mets(MetsVue vue, Map<UUID, ReferenceMenuVue> typesPlat, List<AllergeneMenuVue> allergenes) {
        Optional<MenuDuJourVue.TypePlat> type = Optional.ofNullable(vue.typePlatId())
                .map(id -> new MenuDuJourVue.TypePlat(id, libelles(typesPlat.get(id))));
        return new MenuDuJourVue.MetsDuJour(vue.id(), vue.nom(), type, allergenes);
    }

    private static Map<String, String> libelles(ReferenceMenuVue reference) {
        return reference == null ? Map.of() : reference.libelles();
    }

    private static Map<UUID, ReferenceMenuVue> index(List<ReferenceMenuVue> valeurs) {
        return valeurs.stream().collect(Collectors.toMap(ReferenceMenuVue::id, Function.identity(), (premier, second) -> premier));
    }
}

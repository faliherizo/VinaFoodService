package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Bottin (compositions), registre des surplus et portions servies fixes, vus des recommandations (doublures des ports anticorruption,
 * VF-19) : chaque essai déclare ses mets, ses surplus et ses services ; tout ce qui n'est pas déclaré est inconnu.
 */
public final class SourcesRecommandationFixes implements CompositionsMenu, SurplusMenu, PortionsServiesMenu {

    private final Map<RecetteId, MetsComposeVue> mets = new LinkedHashMap<>();
    private final List<Surplus> surplus = new ArrayList<>();
    private final List<Servi> servis = new ArrayList<>();
    private int lecturesDeSurplus;
    private int lecturesDeServices;

    /** Surplus d'un site. */
    private record Surplus(SiteId site, SurplusMenuVue vue) {
    }

    /** Portions servies d'un mets à un site. */
    private record Servi(SiteId site, ServiceObserve observe) {
    }

    /** Mets actif de ce type (absent : non typé), composé de ces denrées ; rend son identifiant. */
    public RecetteId mets(String nom, UUID typePlat, UUID... denrees) {
        RecetteId id = new RecetteId(UUID.randomUUID());
        mets.put(id, new MetsComposeVue(id.valeur(), nom, typePlat, Set.of(denrees)));
        return id;
    }

    /** Surplus utilisable du site, de ce mets, laissé ce jour, utilisable jusqu'à cette limite ; rend son identifiant. */
    public UUID surplus(SiteId site, RecetteId recette, LocalDate jour, LocalDate limite) {
        SurplusMenuVue vue = new SurplusMenuVue(UUID.randomUUID(), recette.valeur(), mets.get(recette).nom(), new BigDecimal("12"), jour,
                limite);
        surplus.add(new Surplus(site, vue));
        return vue.id();
    }

    public void servi(SiteId site, ServiceObserve observe) {
        servis.add(new Servi(site, observe));
    }

    public int lecturesDeSurplus() {
        return lecturesDeSurplus;
    }

    public int lecturesDeServices() {
        return lecturesDeServices;
    }

    @Override
    public Map<RecetteId, MetsComposeVue> composes(LocataireId locataire, Set<RecetteId> recettes) {
        return mets.entrySet().stream().filter(entree -> recettes.contains(entree.getKey()))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public List<MetsComposeVue> candidats(LocataireId locataire, TypePlatId typePlat, int maximum) {
        return mets.values().stream().filter(vue -> typePlat.valeur().equals(vue.typePlatId()))
                .sorted(Comparator.comparing(MetsComposeVue::nom)).limit(maximum).toList();
    }

    @Override
    public List<SurplusMenuVue> utilisables(LocataireId locataire, SiteId site, LocalDate jour) {
        lecturesDeSurplus++;
        return surplus.stream().filter(lu -> lu.site().equals(site) && !lu.vue().jour().isAfter(jour)
                        && !lu.vue().utiliserAuPlusTard().isBefore(jour)).map(Surplus::vue)
                .sorted(Comparator.comparing(SurplusMenuVue::utiliserAuPlusTard)).limit(MAXIMUM).toList();
    }

    @Override
    public List<ServiceObserve> servies(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        lecturesDeServices++;
        return servis.stream().filter(servi -> servi.site().equals(site) && !servi.observe().jour().isBefore(du)
                && !servi.observe().jour().isAfter(au)).map(Servi::observe).toList();
    }
}

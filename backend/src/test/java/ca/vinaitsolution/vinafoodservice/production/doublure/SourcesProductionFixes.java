package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.DenreesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.SitesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.CoutPortionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.LieuProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferenceProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Modules voisins vus par la production, fixés par le test : sites, référentiels, lieux, mets, denrées et coûts d'un tenant. */
public class SourcesProductionFixes implements SitesProduction, ReferencesProduction, LieuxProduction, MetsProduction,
        DenreesProduction, CoutsProduction {

    private final Set<SiteId> ouverts = new HashSet<>();
    private final Set<SiteId> fermes = new HashSet<>();
    private final Map<String, List<ReferenceProductionVue>> references = new HashMap<>();
    private final Map<SiteId, List<LieuProductionVue>> lieux = new HashMap<>();
    private final Map<RecetteId, MetsProductionVue> mets = new LinkedHashMap<>();
    private final Map<UUID, DenreeProductionVue> denrees = new LinkedHashMap<>();
    private final Map<RecetteId, CoutPortionVue> couts = new HashMap<>();

    public SiteId ouvrir() {
        SiteId site = ProductionFabrique.site();
        ouverts.add(site);
        return site;
    }

    public SiteId fermer() {
        SiteId site = ProductionFabrique.site();
        fermes.add(site);
        return site;
    }

    /** Désigne le rôle (même vide) et y ajoute une valeur, en vigueur ou retirée. */
    public UUID designer(String role, String code, boolean estEnVigueur) {
        UUID id = UUID.randomUUID();
        references.computeIfAbsent(role, cle -> new ArrayList<>())
                .add(new ReferenceProductionVue(id, code, Map.of("fr", code, "en", code), estEnVigueur));
        return id;
    }

    public UUID ranger(SiteId site, String nom) {
        UUID id = UUID.randomUUID();
        lieux.computeIfAbsent(site, cle -> new ArrayList<>()).add(new LieuProductionVue(id, nom.toUpperCase(), nom, Optional.empty()));
        return id;
    }

    public RecetteId inscrireMets(String nom) {
        RecetteId recette = ProductionFabrique.recette();
        mets.put(recette, new MetsProductionVue(recette.valeur(), nom));
        return recette;
    }

    public DenreeProductionVue inscrireDenree(String nom, boolean estActive) {
        DenreeProductionVue denree = new DenreeProductionVue(UUID.randomUUID(), nom, estActive, UUID.randomUUID());
        denrees.put(denree.id(), denree);
        return denree;
    }

    public void couter(RecetteId recette, String coutParPortion, boolean estPartiel) {
        couts.put(recette, new CoutPortionVue(new BigDecimal(coutParPortion), estPartiel));
    }

    @Override
    public boolean estOuvert(LocataireId locataire, SiteId site) {
        return ouverts.contains(site);
    }

    @Override
    public boolean existe(LocataireId locataire, SiteId site) {
        return ouverts.contains(site) || fermes.contains(site);
    }

    @Override
    public Optional<List<ReferenceProductionVue>> valeurs(LocataireId locataire, String role) {
        return Optional.ofNullable(references.get(role)).map(List::copyOf);
    }

    @Override
    public List<LieuProductionVue> lieux(LocataireId locataire, SiteId site) {
        return List.copyOf(lieux.getOrDefault(site, List.of()));
    }

    @Override
    public Page<MetsProductionVue> actifs(LocataireId locataire, Pagination pagination) {
        List<MetsProductionVue> tries = mets.values().stream().sorted(Comparator.comparing(MetsProductionVue::nom)).toList();
        return new Page<>(tries, pagination.page(), pagination.taille(), tries.size());
    }

    @Override
    public Map<RecetteId, MetsProductionVue> parIdentifiants(LocataireId locataire, Set<RecetteId> recettes) {
        Map<RecetteId, MetsProductionVue> trouves = new HashMap<>(mets);
        trouves.keySet().retainAll(recettes);
        return trouves;
    }

    @Override
    public List<DenreeProductionVue> rechercher(LocataireId locataire, String texte) {
        return denrees.values().stream().filter(DenreeProductionVue::estActive).filter(denree -> denree.nom().contains(texte)).toList();
    }

    @Override
    public Optional<DenreeProductionVue> denree(LocataireId locataire, DenreeId denree) {
        return Optional.ofNullable(denrees.get(denree.valeur()));
    }

    @Override
    public Optional<CoutPortionVue> coutParPortion(LocataireId locataire, SiteId site, LocalDate jour, RecetteId recette) {
        return Optional.ofNullable(couts.get(recette));
    }
}

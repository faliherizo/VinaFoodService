package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.MouvementStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PositionStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferenceFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Sources fixes des ports sortants du module finance (sites, denrées et mets, référentiels, stock, coûts) : un seul tenant d'essai,
 * des données fictives réglées par chaque essai.
 */
public final class SourcesFinanceFixes implements StocksTransfert, CoutsTransfert, SitesFinance, ObjetsFinance, ReferencesFinance {

    private final Map<UUID, SiteFinanceVue> sites = new LinkedHashMap<>();
    private final Map<UUID, ObjetFinanceVue> denrees = new LinkedHashMap<>();
    private final Map<UUID, ObjetFinanceVue> mets = new LinkedHashMap<>();
    private final Map<String, List<ReferenceFinanceVue>> designations = new HashMap<>();
    private final Map<String, PositionStockVue> positions = new HashMap<>();
    private final Map<UUID, CoutMetsVue> couts = new HashMap<>();
    private final List<Jambe> sorties = new ArrayList<>();
    private final List<Jambe> entrees = new ArrayList<>();
    private final List<Jambe> retours = new ArrayList<>();
    private final Map<String, List<LotStockVue>> lots = new HashMap<>();

    public SiteFinanceVue site(String code, boolean estActif) {
        SiteFinanceVue site = new SiteFinanceVue(UUID.randomUUID(), code, "Site " + code, estActif);
        sites.put(site.id(), site);
        return site;
    }

    public ObjetFinanceVue denree(String nom, boolean estActive) {
        ObjetFinanceVue denree = new ObjetFinanceVue(UUID.randomUUID(), nom, estActive, Optional.of(UUID.randomUUID()));
        denrees.put(denree.id(), denree);
        return denree;
    }

    public ObjetFinanceVue mets(String nom, boolean estActif) {
        ObjetFinanceVue recette = new ObjetFinanceVue(UUID.randomUUID(), nom, estActif, Optional.empty());
        mets.put(recette.id(), recette);
        return recette;
    }

    public ReferenceFinanceVue designer(String role, String code, boolean estEnVigueur) {
        ReferenceFinanceVue valeur = new ReferenceFinanceVue(UUID.randomUUID(), code, Map.of("fr-CA", code), estEnVigueur);
        designations.computeIfAbsent(role, cle -> new ArrayList<>()).add(valeur);
        return valeur;
    }

    public void stocker(UUID site, UUID denree, String quantite, String coutMoyen) {
        positions.put(site + "/" + denree, new PositionStockVue(denree, new BigDecimal(quantite), new BigDecimal(coutMoyen)));
    }

    public void chiffrer(UUID recette, String coutParPortion, boolean estPartiel) {
        couts.put(recette, new CoutMetsVue(recette, new BigDecimal(coutParPortion), estPartiel));
    }

    /** Lot en stock d'une denrée au site ; la sortie rend la traçabilité des lots désignés. */
    public LotStockVue loter(UUID site, UUID denree, String numero, String quantite) {
        LotStockVue lot = new LotStockVue(UUID.randomUUID(), Optional.of(numero), Optional.of(LocalDate.of(2027, 1, 15)),
                Optional.empty(), new BigDecimal(quantite));
        lots.computeIfAbsent(site + "/" + denree, cle -> new ArrayList<>()).add(lot);
        return lot;
    }

    public List<Jambe> retours() {
        return List.copyOf(retours);
    }

    public List<Jambe> sorties() {
        return List.copyOf(sorties);
    }

    public List<Jambe> entrees() {
        return List.copyOf(entrees);
    }

    @Override
    public Map<UUID, PositionStockVue> positions(LocataireId locataire, SiteId site, Set<UUID> demandees) {
        return demandees.stream().map(denree -> positions.get(site.valeur() + "/" + denree)).filter(position -> position != null)
                .collect(Collectors.toMap(PositionStockVue::denreeId, position -> position));
    }

    @Override
    public List<LotStockVue> lots(LocataireId locataire, SiteId site, DenreeId denree) {
        return List.copyOf(lots.getOrDefault(site.valeur() + "/" + denree.valeur(), List.of()));
    }

    @Override
    public List<MouvementStockVue> sortir(LocataireId locataire, Jambe jambe) {
        sorties.add(jambe);
        return jambe.lignes().stream().map(ligne -> {
            PositionStockVue position = positions.get(jambe.site().valeur() + "/" + ligne.denreeId());
            List<LotStockVue> enStock = lots(locataire, jambe.site(), new DenreeId(ligne.denreeId()));
            List<LotStockVue> sortis = ligne.lots().stream().map(part -> enStock.stream().filter(lot -> lot.lot().equals(part.lot()))
                    .findFirst().map(lot -> new LotStockVue(lot.lot(), lot.numero(), lot.peremption(), lot.congeleLe(), part.quantite()))
                    .orElseThrow()).toList();
            return new MouvementStockVue(ligne.denreeId(), ligne.quantite(), position.coutMoyen(),
                    ligne.quantite().multiply(position.coutMoyen()).setScale(4, RoundingMode.HALF_UP), sortis);
        }).toList();
    }

    @Override
    public List<MouvementStockVue> retourner(LocataireId locataire, Jambe jambe) {
        retours.add(jambe);
        return entrees(jambe);
    }

    @Override
    public List<MouvementStockVue> entrer(LocataireId locataire, Jambe jambe) {
        entrees.add(jambe);
        return entrees(jambe);
    }

    private static List<MouvementStockVue> entrees(Jambe jambe) {
        return jambe.lignes().stream().map(ligne -> new MouvementStockVue(ligne.denreeId(), ligne.quantite(), ligne.coutUnitaire().orElseThrow(),
                ligne.quantite().multiply(ligne.coutUnitaire().orElseThrow()))).toList();
    }

    @Override
    public Map<UUID, CoutMetsVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        return recettes.stream().filter(couts::containsKey).collect(Collectors.toMap(recette -> recette, couts::get));
    }

    @Override
    public Optional<SiteFinanceVue> site(LocataireId locataire, SiteId site) {
        return Optional.ofNullable(sites.get(site.valeur()));
    }

    @Override
    public List<SiteFinanceVue> sites(LocataireId locataire) {
        return List.copyOf(sites.values());
    }

    @Override
    public Map<UUID, ObjetFinanceVue> denrees(LocataireId locataire, Set<UUID> demandees) {
        return demandees.stream().filter(denrees::containsKey).collect(Collectors.toMap(id -> id, denrees::get));
    }

    @Override
    public Map<UUID, ObjetFinanceVue> mets(LocataireId locataire, Set<UUID> recettes) {
        return recettes.stream().filter(mets::containsKey).collect(Collectors.toMap(id -> id, mets::get));
    }

    @Override
    public List<ObjetFinanceVue> rechercherDenrees(LocataireId locataire, String texte) {
        return denrees.values().stream().filter(ObjetFinanceVue::estActif)
                .filter(denree -> denree.nom().toLowerCase().contains(texte.toLowerCase())).limit(20).toList();
    }

    @Override
    public Page<ObjetFinanceVue> metsActifs(LocataireId locataire, Pagination pagination) {
        List<ObjetFinanceVue> actifs = mets.values().stream().filter(ObjetFinanceVue::estActif).toList();
        return new Page<>(actifs.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), actifs.size());
    }

    @Override
    public Optional<List<ReferenceFinanceVue>> valeurs(LocataireId locataire, String role) {
        return Optional.ofNullable(designations.get(role)).map(List::copyOf);
    }
}

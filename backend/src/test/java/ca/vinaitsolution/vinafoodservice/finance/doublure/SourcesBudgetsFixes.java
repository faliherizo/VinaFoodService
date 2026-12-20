package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsRecettesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.MenusFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PresencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AffectationFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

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
 * Sources fixes des budgets (sites, prestataires affectés, présences, menus, coûts de revient, achats), réglées par chaque essai. Les
 * présences, menus et coûts valent pour toutes les semaines.
 */
public final class SourcesBudgetsFixes implements SitesFinance, PrestatairesFinance, PresencesFinance, MenusFinance, CoutsRecettesFinance,
        AchatsFinance {

    private final Map<UUID, SiteFinanceVue> sites = new LinkedHashMap<>();
    private final List<Affecte> prestataires = new ArrayList<>();
    private final Map<UUID, List<CalculPrevisionnel.RepasPrevu>> presences = new HashMap<>();
    private final Map<UUID, List<CalculPrevisionnel.MenuServi>> menus = new HashMap<>();
    private final Map<UUID, CalculPrevisionnel.CoutRecette> couts = new HashMap<>();
    private final Map<UUID, AchatFinanceVue> achats = new HashMap<>();

    /** Nouveau site actif, nommé par son code. */
    public UUID site(String code) {
        UUID id = UUID.randomUUID();
        sites.put(id, new SiteFinanceVue(id, code, code, true));
        return id;
    }

    /** Affectation d'un prestataire à un site, du premier jour servi au premier jour non servi (sans fin : toujours en cours). */
    private record Affecte(PrestataireSiteFinanceVue prestataire, LocalDate debut, Optional<LocalDate> fin) {

        boolean dessert(LocalDate jour) {
            return !jour.isBefore(debut) && fin.filter(premierNonServi -> !jour.isBefore(premierNonServi)).isEmpty();
        }
    }

    /** Le prestataire donné dessert le site, de tout temps. */
    public void affecter(UUID site, UUID prestataire, String nom) {
        prestataires.add(new Affecte(new PrestataireSiteFinanceVue(site, prestataire, nom), LocalDate.MIN, Optional.empty()));
    }

    /** Le prestataire donné dessert le site du jour {@code debut} au jour {@code fin} exclu. */
    public void affecter(PrestataireSiteFinanceVue prestataire, LocalDate debut, LocalDate fin) {
        prestataires.add(new Affecte(prestataire, debut, Optional.of(fin)));
    }

    public void prevoir(UUID site, CalculPrevisionnel.RepasPrevu repas) {
        presences.computeIfAbsent(site, cle -> new ArrayList<>()).add(repas);
    }

    public void servir(UUID site, CalculPrevisionnel.MenuServi menu) {
        menus.computeIfAbsent(site, cle -> new ArrayList<>()).add(menu);
    }

    public void chiffrer(UUID recette, CalculPrevisionnel.CoutRecette cout) {
        couts.put(recette, cout);
    }

    public void acheter(UUID commande, AchatFinanceVue achat) {
        achats.put(commande, achat);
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
    public List<PrestataireSiteFinanceVue> prestataires(LocataireId locataire, LocalDate jour) {
        return prestataires.stream().filter(affecte -> affecte.dessert(jour)).map(Affecte::prestataire).toList();
    }

    @Override
    public List<AffectationFinanceVue> affectations(LocataireId locataire, Exercice exercice) {
        PeriodeService entier = PeriodeService.exercice(exercice);
        return prestataires.stream().flatMap(affecte -> entier.inter(affecte.debut(), affecte.fin().map(fin -> fin.minusDays(1))
                        .orElse(exercice.au())).map(periode -> new AffectationFinanceVue(affecte.prestataire().siteId(),
                        affecte.prestataire().prestataireId(), affecte.prestataire().nom(), periode)).stream())
                .toList();
    }

    @Override
    public List<CalculPrevisionnel.RepasPrevu> presences(LocataireId locataire, SiteId site, SemaineIso semaine) {
        return presences.getOrDefault(site.valeur(), List.of());
    }

    @Override
    public List<CalculPrevisionnel.MenuServi> menus(LocataireId locataire, SiteId site, SemaineIso semaine) {
        return menus.getOrDefault(site.valeur(), List.of());
    }

    @Override
    public Map<UUID, CalculPrevisionnel.CoutRecette> couts(LocataireId locataire, SiteId site, SemaineIso semaine, Set<UUID> recettes) {
        return couts.entrySet().stream().filter(cout -> recettes.contains(cout.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Optional<AchatFinanceVue> achat(LocataireId locataire, CommandeId commande) {
        return Optional.ofNullable(achats.get(commande.valeur()));
    }
}

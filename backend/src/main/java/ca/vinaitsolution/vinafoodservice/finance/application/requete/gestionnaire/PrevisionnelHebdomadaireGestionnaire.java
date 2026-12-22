package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SourcesPrevisionnel;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.PrevisionnelHebdomadaireRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PeriodesPrestataire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelHebdomadaireVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelSaisiVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PrevisionnelTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Prévisionnel hebdomadaire et réel de six semaines (VF-22, EF-52 ; ADR 0104, 0160) : pour chaque site retenu et chaque semaine, le
 * prévisionnel saisi par le prestataire s'il existe, sinon le coût prévu calculé à partir des présences prévues, des menus approuvés et
 * des coûts de revient publiés (jamais leurs tables) ; le réalisé vient du journal. Tous les sites de la portée : au plus 20. Pour une
 * personne rattachée à un prestataire (ADR 0195), le réalisé ne compte que les jours couverts par ses budgets, et les saisies que les
 * semaines où il desservait le site (celles qu'il a pu saisir), jamais celles d'un prédécesseur.
 */
public class PrevisionnelHebdomadaireGestionnaire {

    public static final int SEMAINES = 6;
    public static final int SITES_MAX = 20;

    private final SourcesPrevisionnel sources;
    private final SitesBudgets sites;
    private final LecturesBudgets lectures;
    private final ContexteBudgets services;

    public PrevisionnelHebdomadaireGestionnaire(SourcesPrevisionnel sources, SitesBudgets sites, LecturesBudgets lectures,
                                                ContexteBudgets services) {
        this.sources = sources;
        this.sites = sites;
        this.lectures = lectures;
        this.services = services;
    }

    @LectureComposeeBornee(borne = "six semaines, au plus vingt sites : présences, menus et coûts publiés de la fenêtre, journal par jour")
    public PrevisionnelHebdomadaireVue traiter(PrevisionnelHebdomadaireRequete requete) {
        Optional<Set<SiteId>> portee = services.portee().sites(PermissionBudget.LIRE);
        SemaineIso fin = requete.semaine().map(SemaineIso::lire).orElseGet(() -> SemaineIso.de(services.horloge().aujourdhui()));
        List<SemaineIso> semaines = IntStream.range(0, SEMAINES).mapToObj(rang -> SemaineIso.de(fin.du().minusWeeks(SEMAINES - 1L - rang)))
                .toList();
        Set<SiteId> retenus = retenir(requete, portee);
        CriteresFenetre fenetre = new CriteresFenetre(semaines.getFirst().du(), fin.au(), retenus);
        Optional<UUID> rattache = services.portee().prestataire().filter(prestataire -> !retenus.isEmpty());
        Optional<PeriodesPrestataire> part = rattache
                .map(prestataire -> PeriodesPrestataire.lire(lectures.budgets(), requete.locataire(), prestataire, fenetre));
        Optional<PeriodesPrestataire> service = rattache
                .map(prestataire -> PeriodesPrestataire.desservies(sites.prestataires(), requete.locataire(), prestataire, fenetre));
        Map<String, BigDecimal> saisis = retenus.isEmpty() ? Map.of() : lectures.ecritures().previsionnels(requete.locataire(), fenetre)
                .stream().filter(saisi -> service.map(periodes -> periodes.touche(saisi.siteId(), saisi.semaine().du(),
                        saisi.semaine().au())).orElse(true))
                .collect(Collectors.toMap(saisi -> cle(saisi.siteId(), saisi.semaine()), PrevisionnelSaisiVue::montant));
        List<CumulJourVue> jours = jours(requete.locataire(), fenetre, part);
        List<PrevisionnelHebdomadaireVue.SemainePrevisionnelleVue> resultat = semaines.stream()
                .map(semaine -> semaine(requete.locataire(), semaine, retenus, new Releves(saisis, jours))).toList();
        boolean estModifiable = requete.site().map(site -> services.portee().couvre(PermissionBudget.PREVISIONNEL, new SiteId(site)))
                .orElse(false);
        return new PrevisionnelHebdomadaireVue(fenetre.du(), fenetre.au(), requete.site(), estModifiable, resultat);
    }

    /** Réalisé par jour : tout le journal des sites, ou, pour un prestataire, les seuls jours que ses budgets couvrent. */
    private List<CumulJourVue> jours(LocataireId locataire, CriteresFenetre fenetre, Optional<PeriodesPrestataire> part) {
        if (fenetre.sites().isEmpty()) {
            return List.of();
        }
        return part.map(periodes -> lectures.ecritures().cumulsParSiteEtJour(locataire, fenetre).stream()
                        .filter(jour -> periodes.couvre(jour.siteId(), jour.jour()))
                        .map(jour -> new CumulJourVue(jour.jour(), jour.nature(), jour.somme())).toList())
                .orElseGet(() -> lectures.ecritures().cumulsParJour(locataire, fenetre));
    }

    private Set<SiteId> retenir(PrevisionnelHebdomadaireRequete requete, Optional<Set<SiteId>> portee) {
        Set<SiteId> disponibles = sites.sites(requete.locataire(), portee, services.portee().prestataire(), services.horloge().aujourdhui())
                .stream()
                .map(site -> new SiteId(site.id())).collect(Collectors.toSet());
        if (requete.site().isPresent()) {
            SiteId site = new SiteId(requete.site().get());
            if (!disponibles.contains(site)) {
                throw new SiteIntrouvable();
            }
            return Set.of(site);
        }
        if (disponibles.size() > SITES_MAX) {
            throw new PrevisionnelTropVaste();
        }
        return disponibles;
    }

    /** Saisies par site et semaine, et cumuls quotidiens du journal. */
    private static final class Releves {

        private final Map<String, BigDecimal> saisis;
        private final List<CumulJourVue> jours;

        Releves(Map<String, BigDecimal> saisis, List<CumulJourVue> jours) {
            this.saisis = saisis;
            this.jours = jours;
        }

        Map<String, BigDecimal> saisis() {
            return saisis;
        }

        List<CumulJourVue> jours() {
            return jours;
        }
    }

    private PrevisionnelHebdomadaireVue.SemainePrevisionnelleVue semaine(LocataireId locataire, SemaineIso semaine, Set<SiteId> retenus,
                                                                       Releves releves) {
        BigDecimal retenu = BigDecimal.ZERO.setScale(2);
        BigDecimal calcule = BigDecimal.ZERO.setScale(2);
        Optional<BigDecimal> saisi = Optional.empty();
        List<CalculPrevisionnel.Facteurs> facteurs = new ArrayList<>();
        for (SiteId site : retenus.stream().sorted((un, autre) -> un.valeur().compareTo(autre.valeur())).toList()) {
            CalculPrevisionnel.Prevision prevision = calculer(locataire, site, semaine);
            Optional<BigDecimal> saisie = Optional.ofNullable(releves.saisis().get(cle(site.valeur(), semaine)));
            calcule = calcule.add(prevision.montant());
            retenu = retenu.add(saisie.orElse(prevision.montant()));
            if (saisie.isPresent()) {
                saisi = Optional.of(saisi.orElse(BigDecimal.ZERO.setScale(2)).add(saisie.get()));
            }
            facteurs.add(prevision.facteurs());
        }
        BigDecimal realise = releves.jours().stream().filter(jour -> !jour.jour().isBefore(semaine.du()) && !jour.jour().isAfter(semaine.au()))
                .reduce(Cumuls.AUCUN, (somme, jour) -> somme.plus(jour.nature(), jour.somme()), Cumuls::plus).realise();
        return new PrevisionnelHebdomadaireVue.SemainePrevisionnelleVue(semaine,
                new PrevisionnelHebdomadaireVue.Montants(retenu, calcule, realise), saisi, sommer(facteurs));
    }

    private CalculPrevisionnel.Prevision calculer(LocataireId locataire, SiteId site, SemaineIso semaine) {
        List<CalculPrevisionnel.MenuServi> menus = sources.menus().menus(locataire, site, semaine);
        Set<UUID> recettes = menus.stream().flatMap(menu -> menu.recettes().stream()).collect(Collectors.toSet());
        Map<UUID, CalculPrevisionnel.CoutRecette> couts = recettes.isEmpty() ? Map.of()
                : sources.couts().couts(locataire, site, semaine, recettes);
        return CalculPrevisionnel.calculer(new CalculPrevisionnel.Sources(sources.presences().presences(locataire, site, semaine), menus,
                couts));
    }

    private static CalculPrevisionnel.Facteurs sommer(List<CalculPrevisionnel.Facteurs> facteurs) {
        return facteurs.stream().reduce(new CalculPrevisionnel.Facteurs(0, 0, 0, 0, 0), (un, autre) -> new CalculPrevisionnel.Facteurs(
                un.presences() + autre.presences(), un.repasSansMenu() + autre.repasSansMenu(),
                un.repasSansPrevision() + autre.repasSansPrevision(), un.recettesNonChiffrees() + autre.recettesNonChiffrees(),
                un.coutsPartiels() + autre.coutsPartiels()));
    }

    private static String cle(UUID site, SemaineIso semaine) {
        return site + "/" + semaine;
    }
}

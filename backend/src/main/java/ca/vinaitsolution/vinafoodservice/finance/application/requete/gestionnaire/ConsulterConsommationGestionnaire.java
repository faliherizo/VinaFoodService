package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AttributionEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Frequence;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.MontantsServis;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Consommation des budgets d'un exercice (VF-22, EF-51 à EF-53 ; ADR 0104, 0159, 0173) : pour chaque site de la portée de
 * {@code finance.budget.lire}, filtré par site et prestataire, la somme de ses budgets approuvés, le budget au jour, l'engagé, le
 * réalisé, le solde à payer, le disponible et l'écart classé par les seuils du tenant ; la part de chaque prestataire sur sa période et
 * les écritures qu'aucune période ne couvre ; leur ensemble ; et chaque période de la fréquence. Filtré par prestataire, un site ne
 * compte que les budgets de ce prestataire et les écritures que leurs périodes couvrent. Pour une personne rattachée à un prestataire
 * (ADR 0195), ce filtre est imposé : seule la part de son prestataire, jamais le total du site ni le non attribué ; un filtre qui
 * désigne un autre prestataire ne retient aucun site.
 */
public class ConsulterConsommationGestionnaire {

    private final SitesBudgets sites;
    private final LecturesBudgets lectures;
    private final ContexteBudgets services;

    public ConsulterConsommationGestionnaire(SitesBudgets sites, LecturesBudgets lectures, ContexteBudgets services) {
        this.sites = sites;
        this.lectures = lectures;
        this.services = services;
    }

    /**
     * Site retenu, ses budgets de l'exercice (ceux du prestataire filtré, s'il l'est) et le jour de la mesure. Classe et non record :
     * les accesseurs d'un record sont publics, et une lecture publique d'un gestionnaire de requête doit être bornée (ADR 0050).
     */
    private static final class SiteRetenu {

        private final ReferencesBudgetsVue.SiteReferenceVue site;
        private final List<BudgetExerciceVue> budgets;
        private final LocalDate jour;

        SiteRetenu(ReferencesBudgetsVue.SiteReferenceVue site, List<BudgetExerciceVue> budgets, LocalDate jour) {
            this.site = site;
            this.budgets = List.copyOf(budgets);
            this.jour = jour;
        }

        ReferencesBudgetsVue.SiteReferenceVue site() {
            return site;
        }

        List<BudgetExerciceVue> budgets() {
            return budgets;
        }

        List<MontantsServis> approuves() {
            return budgets.stream().flatMap(budget -> budget.servis().stream()).toList();
        }

        /** Le budget en vigueur au jour, sinon le dernier de l'exercice. */
        Optional<BudgetExerciceVue> enVigueur() {
            return budgets.stream().filter(budget -> budget.periode().contient(jour)).findFirst()
                    .or(() -> budgets.stream().reduce((premier, second) -> second));
        }

        Optional<UUID> prestataire() {
            return enVigueur().map(budget -> budget.prestataire().prestataireId())
                    .or(() -> site.prestataire().map(PrestataireSiteFinanceVue::prestataireId));
        }
    }

    /**
     * Mesure, présence d'un filtre par prestataire, part imposée d'un prestataire rattaché (seules les écritures attribuées à ses
     * budgets, même sur un site où il n'en a aucun) et cumuls par site et par jour.
     */
    private static final class Contexte {

        private final ConsommationBudget.Mesure mesure;
        private final boolean filtre;
        private final boolean part;
        private final Map<UUID, List<CumulSiteJourVue>> jours;

        Contexte(ConsommationBudget.Mesure mesure, PartBudget part, boolean filtre, Map<UUID, List<CumulSiteJourVue>> jours) {
            this.mesure = mesure;
            this.part = part instanceof PartBudget.DuPrestataire;
            this.filtre = this.part || filtre;
            this.jours = jours;
        }
    }

    @LectureComposeeBornee(borne = "les sites de la portée (au plus quelques centaines), leurs budgets et des cumuls par site et par jour de l’exercice")
    public ConsommationVue traiter(ConsulterConsommationRequete requete) {
        Optional<Set<SiteId>> portee = services.portee().sites(PermissionBudget.LIRE);
        LocalDate aujourdhui = services.horloge().aujourdhui();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Exercice> exercice = erreurs.champ(() -> new Exercice(requete.exercice().orElse(aujourdhui.getYear())));
        Optional<Frequence> frequence = erreurs.champ(() -> Frequence.lire(requete.filtre().frequence().orElse(Frequence.MENSUELLE.name())));
        erreurs.verifier();
        PartBudget part = services.portee().part();
        List<SiteRetenu> retenus = retenus(requete, portee, part, exercice.orElseThrow());
        SeuilsBudget seuils = lectures.budgets().parametres(requete.locataire()).map(ParametresBudgetVue::seuils).orElse(SeuilsBudget.PAR_DEFAUT);
        ConsommationBudget.Mesure mesure = new ConsommationBudget.Mesure(exercice.orElseThrow(), aujourdhui, seuils);
        Contexte contexte = new Contexte(mesure, part, requete.filtre().prestataire().isPresent(),
                jours(requete.locataire(), retenus, mesure.exercice()));
        return vue(requete.locataire(), contexte, retenus, frequence.orElseThrow());
    }

    private ConsommationVue vue(LocataireId locataire, Contexte contexte, List<SiteRetenu> retenus, Frequence frequence) {
        ConsommationBudget.Mesure mesure = contexte.mesure;
        List<Mesuree> mesurees = retenus.stream().map(retenu -> mesurer(retenu, contexte)).toList();
        List<ConsommationVue.SiteConsommationVue> parSite = mesurees.stream().map(mesuree -> mesuree.vue).toList();
        ConsommationBudget.Consommation ensemble = ConsommationBudget.ensemble(parSite.stream()
                .map(ConsommationVue.SiteConsommationVue::consommation).toList(), mesure.seuils());
        return new ConsommationVue(new ConsommationVue.Mesure(mesure.exercice(), frequence, mesure.aujourdhui(),
                ConsommationBudget.partEcoulee(mesure.exercice(), mesure.aujourdhui()), mesure.seuils(), services.tenue().de(locataire).code()),
                ensemble, parSite, periodes(mesurees, mesure.exercice(), frequence.periodes(mesure.exercice())));
    }

    /**
     * Sites retenus : pour une personne rattachée à un prestataire, sa seule part, et rien si le filtre désigne un autre prestataire
     * (après le contrôle du site, pour qu'un site hors portée reste introuvable) ; sinon le filtre du client, s'il y en a un.
     */
    private List<SiteRetenu> retenus(ConsulterConsommationRequete requete, Optional<Set<SiteId>> portee, PartBudget part,
                                     Exercice exercice) {
        Optional<UUID> filtre = requete.filtre().prestataire();
        if (part instanceof PartBudget.DuPrestataire(UUID rattache)) {
            List<SiteRetenu> siens = retenir(requete, new Selection(portee, part, Optional.of(rattache)), exercice);
            return filtre.filter(demande -> !demande.equals(rattache)).isPresent() ? List.of() : siens;
        }
        return retenir(requete, new Selection(portee, part, filtre), exercice);
    }

    /** Sites de la portée, part de la personne et prestataire retenu (classe et non record, comme {@link SiteRetenu}). */
    private static final class Selection {

        private final Optional<Set<SiteId>> portee;
        private final PartBudget part;
        private final Optional<UUID> prestataire;

        Selection(Optional<Set<SiteId>> portee, PartBudget part, Optional<UUID> prestataire) {
            this.portee = portee;
            this.part = part;
            this.prestataire = prestataire;
        }
    }

    private List<SiteRetenu> retenir(ConsulterConsommationRequete requete, Selection selection, Exercice exercice) {
        LocalDate jour = exercice.borner(services.horloge().aujourdhui());
        List<ReferencesBudgetsVue.SiteReferenceVue> disponibles = sites.sites(requete.locataire(), selection.portee, selection.part, jour);
        Optional<UUID> site = requete.filtre().site();
        if (site.isPresent() && disponibles.stream().noneMatch(disponible -> disponible.id().equals(site.get()))) {
            throw new SiteIntrouvable();
        }
        Optional<UUID> prestataire = selection.prestataire;
        Map<UUID, List<BudgetExerciceVue>> budgets = lectures.budgets().budgetsExercice(requete.locataire(), exercice).stream()
                .filter(budget -> prestataire.map(budget.prestataire().prestataireId()::equals).orElse(true))
                .collect(Collectors.groupingBy(BudgetExerciceVue::siteId));
        return disponibles.stream().filter(disponible -> site.map(disponible.id()::equals).orElse(true))
                .map(disponible -> new SiteRetenu(disponible, budgets.getOrDefault(disponible.id(), List.of()), jour))
                .filter(retenu -> prestataire.map(attendu -> retenu.prestataire().filter(attendu::equals).isPresent()).orElse(true))
                .toList();
    }

    private Map<UUID, List<CumulSiteJourVue>> jours(LocataireId locataire, List<SiteRetenu> retenus, Exercice exercice) {
        if (retenus.isEmpty()) {
            return Map.of();
        }
        CriteresFenetre fenetre = new CriteresFenetre(exercice.du(), exercice.au(),
                retenus.stream().map(retenu -> new SiteId(retenu.site().id())).collect(Collectors.toSet()));
        return lectures.ecritures().cumulsParSiteEtJour(locataire, fenetre).stream().collect(Collectors.groupingBy(CumulSiteJourVue::siteId));
    }

    /** Un site mesuré : sa vue publiée, ses budgets servis et les cumuls du jour qui comptent pour lui (séries par période). */
    private static final class Mesuree {

        private final ConsommationVue.SiteConsommationVue vue;
        private final List<MontantsServis> approuves;
        private final List<CumulJourVue> jours;

        Mesuree(ConsommationVue.SiteConsommationVue vue, List<MontantsServis> approuves, List<CumulJourVue> jours) {
            this.vue = vue;
            this.approuves = approuves;
            this.jours = jours;
        }
    }

    private static Mesuree mesurer(SiteRetenu retenu, Contexte contexte) {
        List<CumulSiteJourVue> jours = contexte.jours.getOrDefault(retenu.site().id(), List.of());
        AttributionEcritures.Attribution attribution = AttributionEcritures.attribuer(retenu.budgets(), jours);
        boolean restreint = contexte.part || contexte.filtre && !retenu.budgets().isEmpty();
        Cumuls cumuls = restreint ? attribution.attribue() : attribution.total();
        List<ConsommationVue.PartPrestataireVue> parts = retenu.budgets().stream().map(budget -> new ConsommationVue.PartPrestataireVue(
                budget.budgetId(), budget.prestataire(), budget.periode(), budget.etat(), ConsommationBudget.site(budget.servis().stream()
                        .toList(), attribution.du(budget.budgetId()), contexte.mesure))).toList();
        Optional<BudgetExerciceVue> enVigueur = retenu.enVigueur();
        ConsommationVue.SiteConsommationVue vue = new ConsommationVue.SiteConsommationVue(site(retenu), enVigueur.map(BudgetExerciceVue::budgetId),
                enVigueur.map(BudgetExerciceVue::etat), ConsommationBudget.site(retenu.approuves(), cumuls, contexte.mesure),
                new ConsommationVue.Parts(parts, contexte.filtre ? Cumuls.AUCUN : attribution.nonAttribue()));
        return new Mesuree(vue, retenu.approuves(), restreint ? attribution.attribues() : jours.stream()
                .map(jour -> new CumulJourVue(jour.jour(), jour.nature(), jour.somme())).toList());
    }

    /** Le site, nommé par le prestataire de son budget en vigueur s'il en a un, sinon par celui qui le dessert au jour. */
    private static ReferencesBudgetsVue.SiteReferenceVue site(SiteRetenu retenu) {
        ReferencesBudgetsVue.SiteReferenceVue site = retenu.site();
        return new ReferencesBudgetsVue.SiteReferenceVue(site.id(), site.code(), site.nom(),
                retenu.enVigueur().map(BudgetExerciceVue::prestataire).or(site::prestataire));
    }

    private static List<ConsommationVue.PeriodeConsommationVue> periodes(List<Mesuree> mesurees, Exercice exercice, List<PeriodeBudget> periodes) {
        return periodes.stream().map(periode -> {
            BigDecimal budget = mesurees.stream().flatMap(mesuree -> mesuree.approuves.stream())
                    .map(montants -> montants.pour(exercice, periode.du(), periode.au())).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            Cumuls cumuls = mesurees.stream().flatMap(mesuree -> mesuree.jours.stream())
                    .filter(jour -> !jour.jour().isBefore(periode.du()) && !jour.jour().isAfter(periode.au()))
                    .reduce(Cumuls.AUCUN, (somme, jour) -> somme.plus(jour.nature(), jour.somme()), Cumuls::plus);
            return new ConsommationVue.PeriodeConsommationVue(periode, budget, cumuls.realise(), cumuls.engage());
        }).toList();
    }
}

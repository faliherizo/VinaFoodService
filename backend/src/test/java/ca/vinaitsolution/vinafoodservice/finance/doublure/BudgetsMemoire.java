package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelSaisiVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.BudgetsPersistanceMappeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Doublure en mémoire des ports des budgets (VF-22), qui tient le même contrat que les adaptateurs PostgreSQL : un budget par site et
 * exercice, écriture sur la version lue, journal en ajout seul et idempotent par fait, nature et site, factures lues dans la doublure
 * du contrôle des prix.
 */
public final class BudgetsMemoire implements BudgetRepository, JournalRepository, ParametresBudgetRepository, PrevisionnelRepository,
        BudgetsLecture, EcrituresLecture {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final ControlePrixMemoire factures;
    private final Map<BudgetId, Budget> budgets = new LinkedHashMap<>();
    private final List<Ecriture> ecritures = new ArrayList<>();
    private final Map<LocataireId, ParametresBudget> parametres = new LinkedHashMap<>();
    private final List<Saisie> previsionnels = new ArrayList<>();

    private record Saisie(LocataireId locataire, PrevisionnelSaisi saisi) {
    }

    public BudgetsMemoire(ControlePrixMemoire factures) {
        this.factures = factures;
    }

    private static Budget copie(Budget budget) {
        return new Budget(new Budget.Identite(budget.id(), budget.locataire()), budget.affectation(), budget.revisions(), budget.revision());
    }

    @Override
    public void ajouter(Budget budget) {
        boolean estDoublon = budgets.values().stream().anyMatch(autre -> autre.locataire().equals(budget.locataire())
                && autre.affectation().site().equals(budget.affectation().site())
                && autre.affectation().exercice().equals(budget.affectation().exercice())
                && autre.affectation().prestataire().id().equals(budget.affectation().prestataire().id()));
        if (estDoublon) {
            throw new BudgetDejaSaisi();
        }
        budgets.put(budget.id(), copie(budget));
    }

    @Override
    public Optional<Budget> charger(LocataireId locataire, BudgetId budget) {
        return Optional.ofNullable(budgets.get(budget)).filter(trouve -> trouve.locataire().equals(locataire)).map(BudgetsMemoire::copie);
    }

    @Override
    public void enregistrer(Budget budget, VersionAgregat versionLue) {
        Budget enregistre = budgets.get(budget.id());
        if (!enregistre.revision().version().equals(versionLue)) {
            throw enregistre.revision().concurrente();
        }
        budgets.put(budget.id(), copie(budget));
    }

    @Override
    public void inscrire(LocataireId locataire, List<Ecriture> nouvelles) {
        nouvelles.stream().filter(nouvelle -> ecritures.stream().noneMatch(existante -> estMemeFait(existante, nouvelle)))
                .forEach(ecritures::add);
    }

    @Override
    public boolean contient(LocataireId locataire, Ecriture ecriture) {
        return ecritures.stream().anyMatch(existante -> existante.locataire().equals(locataire) && estMemeFait(existante, ecriture));
    }

    private static boolean estMemeFait(Ecriture une, Ecriture autre) {
        return une.locataire().equals(autre.locataire()) && une.origine().source() == autre.origine().source()
                && une.origine().fait().equals(autre.origine().fait()) && une.mouvement().nature() == autre.mouvement().nature()
                && une.imputation().site().equals(autre.imputation().site());
    }

    @Override
    public void verrouillerAchat(LocataireId locataire, CommandeId commande) {
        // Mono-fil : rien à sérialiser.
    }

    @Override
    public void verrouillerFacture(LocataireId locataire, FactureId facture) {
        // Mono-fil : rien à sérialiser.
    }

    @Override
    public RegularisationAchat.Inscrit inscritAchat(LocataireId locataire, CommandeId commande) {
        Predicate<Ecriture> deLaCommande = ecriture -> ecriture.locataire().equals(locataire)
                && ecriture.origine().rattachement().commande().filter(commande.valeur()::equals).isPresent();
        return new RegularisationAchat.Inscrit(somme(deLaCommande, NatureEcriture.ENGAGEMENT),
                somme(deLaCommande, NatureEcriture.COMPTE_A_PAYER));
    }

    private BigDecimal somme(Predicate<Ecriture> filtre, NatureEcriture nature) {
        return ecritures.stream().filter(filtre).filter(ecriture -> ecriture.mouvement().nature() == nature)
                .map(ecriture -> ecriture.mouvement().montant()).reduce(ZERO, BigDecimal::add);
    }

    @Override
    public Optional<BigDecimal> factureAchat(LocataireId locataire, CommandeId commande) {
        return factures(locataire).filter(facture -> facture.entete().commande().id().equals(commande.valeur()))
                .map(FactureFournisseur::montantTenue).reduce(BigDecimal::add);
    }

    private Stream<FactureFournisseur> factures(LocataireId locataire) {
        return factures.factures().stream().filter(facture -> facture.locataire().equals(locataire));
    }

    @Override
    public Optional<SoldeFacture> solde(LocataireId locataire, FactureId facture) {
        return factures(locataire).filter(trouvee -> trouvee.id().equals(facture)).findFirst().map(trouvee -> new SoldeFacture(
                trouvee.entete().emission().numero().valeur(), trouvee.entete().site(), trouvee.taux().cible(), trouvee.montantTenue(),
                debourse(trouvee)));
    }

    private BigDecimal debourse(FactureFournisseur facture) {
        return somme(ecriture -> ecriture.locataire().equals(facture.locataire())
                && ecriture.origine().rattachement().facture().filter(facture.id()::equals).isPresent(), NatureEcriture.DEBOURS);
    }

    @Override
    public Optional<ParametresBudget> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(trouves -> new ParametresBudget(locataire, trouves.seuils(),
                trouves.revision()));
    }

    @Override
    public void enregistrer(ParametresBudget nouveaux, VersionAgregat versionLue) {
        VersionAgregat courante = Optional.ofNullable(parametres.get(nouveaux.locataire())).map(trouves -> trouves.revision().version())
                .orElse(VersionAgregat.INITIALE);
        if (!courante.equals(versionLue)) {
            throw charger(nouveaux.locataire()).orElseThrow().revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), new ParametresBudget(nouveaux.locataire(), nouveaux.seuils(), nouveaux.revision()));
    }

    @Override
    public void inscrire(LocataireId locataire, PrevisionnelSaisi saisi) {
        previsionnels.add(new Saisie(locataire, saisi));
    }

    @Override
    public Page<BudgetVue> budgets(LocataireId locataire, CriteresBudgets criteres, Pagination pagination) {
        List<BudgetVue> retenus = budgets.values().stream().filter(budget -> budget.locataire().equals(locataire))
                .filter(budget -> criteres.exercice().filter(exercice -> !exercice.equals(budget.affectation().exercice())).isEmpty())
                .filter(budget -> criteres.site().filter(site -> !site.equals(budget.affectation().site())).isEmpty())
                .filter(budget -> dansLaPortee(criteres.portee(), budget.affectation().site()))
                .filter(budget -> criteres.etat().filter(etat -> etat != budget.etat()).isEmpty())
                .filter(budget -> criteres.part().voit(budget.affectation().prestataire().id().valeur()))
                .sorted(Comparator.comparing((Budget budget) -> budget.affectation().exercice().annee()).reversed()
                        .thenComparing(budget -> budget.affectation().site().valeur().toString())
                        .thenComparing(budget -> budget.affectation().periode().du()))
                .map(BudgetsPersistanceMappeur::vue).toList();
        return page(retenus, pagination);
    }

    /**
     * Part (ADR 0195) : tout pour le site entier ; pour un prestataire, la date du site tombe dans la période d'un de ses budgets ; rien
     * sans part.
     */
    private boolean dansLaPart(LocataireId locataire, PartBudget part, SiteId site, LocalDate jour) {
        return switch (part) {
            case PartBudget.SiteEntier entier -> true;
            case PartBudget.DuPrestataire(UUID attendu) -> budgets.values().stream().anyMatch(budget -> budget.locataire().equals(locataire)
                    && budget.affectation().site().equals(site) && budget.affectation().prestataire().id().valeur().equals(attendu)
                    && budget.affectation().periode().contient(jour));
            case PartBudget.Aucune aucune -> false;
        };
    }

    private static boolean dansLaPortee(Optional<Set<SiteId>> portee, SiteId site) {
        return portee.map(sites -> sites.contains(site)).orElse(true);
    }

    private static <T> Page<T> page(List<T> tous, Pagination pagination) {
        return new Page<>(tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), tous.size());
    }

    @Override
    public Optional<BudgetDetailVue> budget(LocataireId locataire, BudgetId budget) {
        return charger(locataire, budget).map(BudgetsPersistanceMappeur::detail);
    }

    @Override
    public List<BudgetExerciceVue> budgetsExercice(LocataireId locataire, Exercice exercice) {
        return budgets.values().stream().filter(budget -> budget.locataire().equals(locataire))
                .filter(budget -> budget.affectation().exercice().equals(exercice))
                .map(budget -> new BudgetExerciceVue(budget.id().valeur(), budget.affectation().site().valeur(),
                        new PrestataireSiteFinanceVue(budget.affectation().site().valeur(), budget.affectation().prestataire().id().valeur(),
                                budget.affectation().prestataire().nom()), budget.etat(),
                        budget.approuvee().map(Budget.RevisionBudget::montants), budget.affectation().periode()))
                .sorted(Comparator.comparing((BudgetExerciceVue vue) -> vue.siteId().toString()).thenComparing(vue -> vue.periode().du()))
                .toList();
    }

    @Override
    public Optional<ParametresBudgetVue> parametres(LocataireId locataire) {
        return charger(locataire).map(trouves -> new ParametresBudgetVue(trouves.seuils(), trouves.revision().version().numero()));
    }

    private Stream<Ecriture> fenetre(LocataireId locataire, CriteresFenetre fenetre) {
        return ecritures.stream().filter(ecriture -> ecriture.locataire().equals(locataire))
                .filter(ecriture -> entre(ecriture.imputation().date(), fenetre.du(), fenetre.au()))
                .filter(ecriture -> fenetre.sites().contains(ecriture.imputation().site()));
    }

    private static boolean entre(LocalDate jour, LocalDate du, LocalDate au) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }

    @Override
    public List<CumulSiteVue> cumulsParSite(LocataireId locataire, CriteresFenetre fenetre) {
        return cumuls(fenetre(locataire, fenetre), ecriture -> List.of(ecriture.imputation().site().valeur(), ecriture.mouvement().nature()))
                .entrySet().stream().map(entree -> new CumulSiteVue((UUID) entree.getKey().get(0),
                        (NatureEcriture) entree.getKey().get(1), entree.getValue())).toList();
    }

    @Override
    public List<CumulSiteJourVue> cumulsParSiteEtJour(LocataireId locataire, CriteresFenetre fenetre) {
        return cumuls(fenetre(locataire, fenetre), ecriture -> List.of(ecriture.imputation().site().valeur(), ecriture.imputation().date(),
                ecriture.mouvement().nature())).entrySet().stream().map(entree -> new CumulSiteJourVue((UUID) entree.getKey().get(0),
                (LocalDate) entree.getKey().get(1), (NatureEcriture) entree.getKey().get(2), entree.getValue())).toList();
    }

    @Override
    public List<CumulJourVue> cumulsParJour(LocataireId locataire, CriteresFenetre fenetre) {
        return cumuls(fenetre(locataire, fenetre), ecriture -> List.of(ecriture.imputation().date(), ecriture.mouvement().nature()))
                .entrySet().stream().map(entree -> new CumulJourVue((LocalDate) entree.getKey().get(0),
                        (NatureEcriture) entree.getKey().get(1), entree.getValue())).toList();
    }

    private static Map<List<Object>, BigDecimal> cumuls(Stream<Ecriture> retenues, Function<Ecriture, List<Object>> cle) {
        return retenues.collect(Collectors.groupingBy(cle, LinkedHashMap::new, Collectors.reducing(ZERO,
                ecriture -> ecriture.mouvement().montant(), BigDecimal::add)));
    }

    @Override
    public Page<EcritureVue> ecritures(LocataireId locataire, CriteresEcritures criteres, Pagination pagination) {
        List<EcritureVue> retenues = ecritures.stream().filter(ecriture -> ecriture.locataire().equals(locataire))
                .filter(ecriture -> criteres.exercice().contient(ecriture.imputation().date()))
                .filter(ecriture -> criteres.site().filter(site -> !site.equals(ecriture.imputation().site())).isEmpty())
                .filter(ecriture -> dansLaPortee(criteres.portee(), ecriture.imputation().site()))
                .filter(ecriture -> criteres.nature().filter(nature -> nature != ecriture.mouvement().nature()).isEmpty())
                .filter(ecriture -> dansLaPart(locataire, criteres.part(), ecriture.imputation().site(), ecriture.imputation().date()))
                .sorted(Comparator.comparing((Ecriture ecriture) -> ecriture.imputation().date())
                        .thenComparing(ecriture -> ecriture.inscrite().le()).reversed())
                .map(ecriture -> new EcritureVue(ecriture.id().valeur(), new EcritureVue.Lieu(ecriture.imputation().site().valeur(), ""),
                        ecriture.imputation().date(), new EcritureVue.Montant(ecriture.mouvement().nature().name(),
                        ecriture.mouvement().montant(), ecriture.mouvement().devise().code()),
                        new EcritureVue.Origine(ecriture.origine().source().name(), ecriture.origine().reference()), ecriture.inscrite().le(),
                        ecriture.origine().rattachement().facture().flatMap(id -> factures(locataire).filter(f -> f.id().equals(id))
                                .findFirst()).flatMap(BudgetsMemoire::conversion)))
                .toList();
        return page(retenues, pagination);
    }

    private static Optional<ConversionVue> conversion(FactureFournisseur facture) {
        return Optional.of(facture.taux()).filter(TauxApplique::estConversion).map(taux -> new ConversionVue(taux.source().code(),
                facture.montant(), taux.taux(), taux.dateEffet()));
    }

    @Override
    public Page<CompteAPayerVue> comptesAPayer(LocataireId locataire, CriteresEcritures criteres, Pagination pagination) {
        List<CompteAPayerVue> retenus = factures(locataire)
                .filter(facture -> criteres.exercice().contient(facture.entete().emission().date()))
                .filter(facture -> criteres.site().filter(site -> !site.equals(facture.entete().site())).isEmpty())
                .filter(facture -> dansLaPortee(criteres.portee(), facture.entete().site()))
                .filter(facture -> dansLaPart(locataire, criteres.part(), facture.entete().site(), facture.entete().emission().date()))
                .sorted(Comparator.comparing((FactureFournisseur facture) -> facture.entete().emission().date()).reversed()
                        .thenComparing(facture -> facture.entete().emission().numero().valeur()))
                .map(facture -> new CompteAPayerVue(facture.id().valeur(), new CompteAPayerVue.Piece(
                        facture.entete().emission().numero().valeur(), facture.entete().emission().date(), facture.entete().fournisseurNom()),
                        new EcritureVue.Lieu(facture.entete().site().valeur(), ""), facture.montantTenue(), debourse(facture),
                        facture.taux().cible().code(), conversion(facture))).toList();
        return page(retenus, pagination);
    }

    @Override
    public Optional<LocalDate> derniereEcriture(LocataireId locataire) {
        return ecritures.stream().filter(ecriture -> ecriture.locataire().equals(locataire)).map(ecriture -> ecriture.imputation().date())
                .max(Comparator.naturalOrder());
    }

    @Override
    public List<PrevisionnelSaisiVue> previsionnels(LocataireId locataire, CriteresFenetre fenetre, PartBudget part) {
        Map<List<Object>, PrevisionnelSaisi> derniers = new LinkedHashMap<>();
        previsionnels.stream().filter(saisie -> saisie.locataire().equals(locataire)).map(Saisie::saisi)
                .filter(saisi -> fenetre.sites().contains(saisi.site()))
                .filter(saisi -> part instanceof PartBudget.SiteEntier || part instanceof PartBudget.DuPrestataire(UUID prestataire)
                        && saisi.prestataire().filter(auteur -> auteur.valeur().equals(prestataire)).isPresent())
                .filter(saisi -> entre(saisi.semaine().du(), fenetre.du(), fenetre.au()))
                .sorted(Comparator.comparing(saisi -> saisi.par().le()))
                .forEach(saisi -> derniers.put(List.of(saisi.site(), saisi.semaine(), saisi.prestataire()), saisi));
        return derniers.values().stream().map(saisi -> new PrevisionnelSaisiVue(saisi.site().valeur(), saisi.semaine(), saisi.montant(),
                saisi.prestataire().map(PrestataireId::valeur), saisi.par().le())).toList();
    }
}

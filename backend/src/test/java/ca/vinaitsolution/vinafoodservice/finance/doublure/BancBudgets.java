package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ApprouverBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerAchatGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.InscrireEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReviserBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ConsulterConsommationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerBudgetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesBudgetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.PrevisionnelHebdomadaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FraicheurComptableFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SourcesPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc d'essai des budgets : gestionnaires réels sur la doublure, des sources fixes et une portée réglable (VF-22). */
public final class BancBudgets {

    /** Mardi 1er décembre 2026, 15 h UTC. */
    public static final Instant LE = Instant.parse("2026-12-01T15:00:00Z");

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final BudgetsMemoire registres = new BudgetsMemoire(new ControlePrixMemoire());
    public final SourcesBudgetsFixes sources = new SourcesBudgetsFixes();
    public final HorlogeReglable horloge = new HorlogeReglable(LE);
    private final Map<String, Optional<Set<UUID>>> portees = new HashMap<>();
    private PartBudget part = new PartBudget.SiteEntier();
    private final GenerateurIdentifiant identifiants = UUID::randomUUID;
    private final UniteDeTravailFinance unite = Supplier::get;
    private String deviseTenue = "CAD";
    private final DeviseTenue tenue = new DeviseTenue(tenant -> Optional.of(new ParametresFinanceVue(Optional.empty(), deviseTenue, 1)));
    private final PorteeBudgets portee = new PorteeBudgets(new PorteeUtilisateur() {
        @Override
        public Optional<Set<UUID>> installationsAutorisees(String permission) {
            return portees.getOrDefault(permission, Optional.empty());
        }

        @Override
        public Optional<String> fournisseurRattache() {
            return Optional.empty();
        }
    }, () -> part);

    /** La personne est rattachée à ce prestataire (ADR 0195) : ses lectures du budget se limitent à sa part. */
    public void rattacherAuPrestataire(UUID prestataire) {
        part = new PartBudget.DuPrestataire(prestataire);
    }

    /** La personne est du donneur d'ordre : le site entier (ADR 0195). */
    public void donneurDOrdre() {
        part = new PartBudget.SiteEntier();
    }

    /** La personne n'a aucune part du budget : un fournisseur, ou des permissions non résolues (ADR 0195). */
    public void sansPart() {
        part = new PartBudget.Aucune();
    }

    /** Permissions non résolues : aucune permission ne vaut nulle part, et aucune part du budget. */
    public void sansPermissions() {
        for (PermissionBudget permission : PermissionBudget.values()) {
            restreindre(permission);
        }
        sansPart();
    }

    /** Restreint la permission aux seuls sites nommés (aucun : la permission ne vaut nulle part). */
    public void restreindre(PermissionBudget permission, UUID... sites) {
        portees.put(permission.code(), Optional.of(Set.of(sites)));
    }

    /** Fixe la devise de tenue du tenant (CAD par défaut). */
    public void tenirEn(String devise) {
        deviseTenue = devise;
    }

    public PorteeBudgets portee() {
        return portee;
    }

    public SaisirBudgetGestionnaire saisir() {
        return new SaisirBudgetGestionnaire(registres, new SaisirBudgetGestionnaire.Sources(sources, sources, registres),
                new SaisirBudgetGestionnaire.Services(portee, horloge, identifiants, tenue));
    }

    public SaisirPrevisionnelGestionnaire saisirPrevisionnel() {
        return new SaisirPrevisionnelGestionnaire(registres, new SitesBudgets(sources, sources),
                new SaisirPrevisionnelGestionnaire.Services(portee, horloge));
    }

    public InscrireEcrituresGestionnaire inscrire() {
        return new InscrireEcrituresGestionnaire(registres, horloge, identifiants, tenue);
    }

    public ImputerAchatGestionnaire imputerAchat() {
        return new ImputerAchatGestionnaire(registres, sources, new ImputerAchatGestionnaire.Services(unite, horloge, identifiants, tenue));
    }

    public ConsulterConsommationGestionnaire consommation() {
        return new ConsulterConsommationGestionnaire(new SitesBudgets(sources, sources), new LecturesBudgets(registres, registres, locataire -> FraicheurComptableFinanceVue.SANS_CONNECTEUR),
                new ContexteBudgets(portee, horloge, tenue));
    }

    public ListerBudgetsGestionnaire lister() {
        return new ListerBudgetsGestionnaire(registres, new SitesBudgets(sources, sources), portee);
    }

    public LireBudgetGestionnaire lire() {
        return new LireBudgetGestionnaire(registres, new SitesBudgets(sources, sources), portee);
    }

    public ListerEcrituresGestionnaire ecritures() {
        return new ListerEcrituresGestionnaire(registres, new SitesBudgets(sources, sources), new ContexteBudgets(portee, horloge, tenue));
    }

    public ReferencesBudgetsGestionnaire references() {
        return new ReferencesBudgetsGestionnaire(new SitesBudgets(sources, sources), lectures(), new ContexteBudgets(portee, horloge, tenue));
    }

    public ReviserBudgetGestionnaire reviser() {
        return new ReviserBudgetGestionnaire(new AccesBudgets(registres, portee), horloge);
    }

    public ApprouverBudgetGestionnaire approuver() {
        return new ApprouverBudgetGestionnaire(new AccesBudgets(registres, portee), horloge);
    }

    private LecturesBudgets lectures() {
        return new LecturesBudgets(registres, registres, locataire -> FraicheurComptableFinanceVue.SANS_CONNECTEUR);
    }

    public PrevisionnelHebdomadaireGestionnaire previsionnel() {
        return new PrevisionnelHebdomadaireGestionnaire(new SourcesPrevisionnel(sources, sources, sources), new SitesBudgets(sources, sources),
                lectures(), new ContexteBudgets(portee, horloge, tenue));
    }
}

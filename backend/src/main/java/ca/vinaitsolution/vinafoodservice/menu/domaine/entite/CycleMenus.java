package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonConforme;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleVide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Cycle de menus d'un site (VF-07b, VF-08) : à partir de son premier jour, les jours du cycle se suivent de 1 à la durée, puis
 * recommencent. Certains jours sont des journées d'exception (EF-19) ; chaque repas de chaque jour a ses choix (EF-18). Le cycle est
 * versionné (ADR 0040) et passe par la validation de la gestion de contrats (ADR 0120) ; chaque remplacement d'un repas est tracé
 * (EF-27) jusqu'à son enregistrement.
 */
public final class CycleMenus {

    public static final String JOUR_HORS_CYCLE = "menu.exception.jour-hors-cycle";
    public static final String METS_TROP_NOMBREUX = "menu.cycle.mets-trop-nombreux";
    public static final String VARIANTE_METS_ABSENT = "menu.variante.mets-absent";
    public static final String VARIANTES_TROP_NOMBREUSES = "menu.cycle.variantes-trop-nombreuses";
    /** Mets distincts d'un cycle, au plus : le coût et les contrôles les chiffrent en une lecture bornée (ADR 0121). */
    public static final int METS_MAX = 500;
    private static final Revision JAMAIS_MODIFIE = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    private final CycleId id;
    private final LocataireId locataire;
    private final Planification planification;
    private EtatCycle etat;
    private final SortedMap<Integer, JourneeThematiqueId> exceptions = new TreeMap<>();
    private final SortedMap<RepasDuCycle, List<RecetteId>> repas = new TreeMap<>();
    private final Map<RepasDuCycle, VariantesRepas> variantes = new HashMap<>();
    private Suivi suivi;
    private final List<ModificationMenu> modifications = new ArrayList<>();

    /** Site, nom, durée et premier jour : fixés à la création. */
    public record Planification(SiteId site, NomCycle nom, DureeCycle duree, LocalDate debut) {

        public Planification {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(duree, "duree");
            Objects.requireNonNull(debut, "debut");
        }
    }

    /** Version courante (ADR 0040) et validation (ADR 0120). */
    public record Suivi(Revision revision, Validation validation) {

        public static final Suivi INITIAL = new Suivi(JAMAIS_MODIFIE, Validation.AUCUNE);

        public Suivi {
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(validation, "validation");
        }
    }

    /** État, journées d'exception (jour du cycle → journée thématique), repas composés, leurs variantes servies et suivi. */
    public record Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions, Map<RepasDuCycle, List<RecetteId>> repas,
                          Map<RepasDuCycle, VariantesRepas> variantes, Suivi suivi) {

        public Contenu {
            Objects.requireNonNull(etat, "etat");
            exceptions = Map.copyOf(exceptions);
            repas = Map.copyOf(repas);
            variantes = Map.copyOf(variantes);
            Objects.requireNonNull(suivi, "suivi");
        }

        /** Contenu dont chaque mets est servi selon sa composition prévue. */
        public Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions, Map<RepasDuCycle, List<RecetteId>> repas, Suivi suivi) {
            this(etat, exceptions, repas, Map.of(), suivi);
        }

        /** Contenu d'un cycle sans repas composé ni suivi (VF-07). */
        public Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions) {
            this(etat, exceptions, Map.of(), Suivi.INITIAL);
        }
    }

    public CycleMenus(CycleId id, LocataireId locataire, Planification planification, Contenu contenu) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.planification = Objects.requireNonNull(planification, "planification");
        this.etat = contenu.etat();
        this.exceptions.putAll(contenu.exceptions());
        contenu.repas().forEach((repasDuCycle, choix) -> this.repas.put(repasDuCycle, List.copyOf(choix)));
        contenu.variantes().forEach((repasDuCycle, servies) -> {
            VariantesRepas gardees = servies.restreintes(this.repas.getOrDefault(repasDuCycle, List.of()));
            if (!gardees.estVide()) {
                this.variantes.put(repasDuCycle, gardees);
            }
        });
        this.suivi = contenu.suivi();
    }

    /** Nouveau cycle, en brouillon, sans journée d'exception ni repas (VF-07b, CA-6), à la version 0. */
    public static CycleMenus brouillon(CycleId id, LocataireId locataire, Planification planification) {
        return new CycleMenus(id, locataire, planification, new Contenu(EtatCycle.BROUILLON, Map.of()));
    }

    /** Jour du cycle à cette date ; aucun avant le premier jour (VF-07b, CA-10). */
    public OptionalInt jourDuCycle(LocalDate date) {
        return planification.duree().jourDuCycle(planification.debut(), date);
    }

    /** Prévoit (ou remplace) la journée d'exception de ce jour du cycle (VF-07b, CA-9). */
    public void prevoirException(int jour, JourneeThematiqueId journee) {
        verifierModifiable(jour);
        exceptions.put(jour, Objects.requireNonNull(journee, "journee"));
    }

    /** Retire la journée d'exception de ce jour du cycle ; sans effet s'il n'y en avait pas. */
    public void retirerException(int jour) {
        verifierModifiable(jour);
        exceptions.remove(jour);
    }

    /**
     * Remplace les choix d'un repas (EF-18) sur la version lue ; un choix vide efface le repas. Les mets restés au repas gardent leur
     * variante servie (VF-89 : recommandation, scénario appliqué). Le remplacement est tracé (EF-27).
     *
     * @throws CycleNonModifiable   si le cycle est en validation ou approuvé
     * @throws ValidationEchouee     sur {@code jour} hors du cycle, ou {@code choix} au-delà de {@value #METS_MAX} mets distincts
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     */
    public ModificationMenu composer(RepasDuCycle repasDuCycle, ChoixRepas choix, Optional<Motif> motif, Modification modification) {
        return composer(repasDuCycle, new Composition(choix, variantes.getOrDefault(repasDuCycle, VariantesRepas.AUCUNE)
                .restreintes(choix.mets())), motif, modification);
    }

    /** Choix d'un repas et variantes servies de ses mets (VF-89) ; un mets sans variante est servi selon sa composition prévue. */
    public record Composition(ChoixRepas choix, VariantesRepas variantes) {

        public Composition {
            Objects.requireNonNull(choix, "choix");
            Objects.requireNonNull(variantes, "variantes");
        }
    }

    /**
     * Remplace les choix d'un repas et les variantes servies de ses mets (VF-89), exactement comme demandé ; tracé (EF-27), même si
     * seule une variante change.
     *
     * @throws ValidationEchouee sur {@code variantes} si une variante vise un mets absent des choix, ou au-delà de {@value #METS_MAX}
     *                           variantes distinctes dans le cycle ; et comme {@link #composer(RepasDuCycle, ChoixRepas, Optional,
     *                           Modification)}
     */
    public ModificationMenu composer(RepasDuCycle repasDuCycle, Composition composition, Optional<Motif> motif, Modification modification) {
        verifierModifiable(repasDuCycle.jour());
        ChoixRepas choix = composition.choix();
        if (!choix.mets().containsAll(composition.variantes().parMets().keySet())) {
            throw ValidationEchouee.surLeChamp("variantes", VARIANTE_METS_ABSENT);
        }
        Revision suivante = suivi.revision().succeder(modification);
        List<RecetteId> avant = repas.getOrDefault(repasDuCycle, List.of());
        VariantesRepas variantesAvant = variantes.getOrDefault(repasDuCycle, VariantesRepas.AUCUNE);
        SortedMap<RepasDuCycle, List<RecetteId>> apres = repasApres(repasDuCycle, choix);
        Map<RepasDuCycle, VariantesRepas> variantesApres = variantesApres(repasDuCycle, composition.variantes());
        repas.clear();
        repas.putAll(apres);
        variantes.clear();
        variantes.putAll(variantesApres);
        suivi = new Suivi(suivante, suivi.validation());
        ModificationMenu trace = new ModificationMenu(repasDuCycle, new ModificationMenu.Changement(avant, choix.mets(), variantesAvant,
                composition.variantes()), motif, new Acte(modification.auteur(), modification.le()));
        modifications.add(trace);
        return trace;
    }

    /** Repas du cycle une fois ce repas recomposé ; au-delà de {@value #METS_MAX} mets distincts, refus sur {@code choix}. */
    private SortedMap<RepasDuCycle, List<RecetteId>> repasApres(RepasDuCycle repasDuCycle, ChoixRepas choix) {
        SortedMap<RepasDuCycle, List<RecetteId>> apres = new TreeMap<>(repas);
        apres.remove(repasDuCycle);
        if (!choix.estVide()) {
            apres.put(repasDuCycle, choix.mets());
        }
        if (apres.values().stream().flatMap(List::stream).distinct().count() > METS_MAX) {
            throw ValidationEchouee.surLeChamp("choix", METS_TROP_NOMBREUX);
        }
        return apres;
    }

    /** Variantes du cycle une fois ce repas recomposé ; au-delà de {@value #METS_MAX} variantes distinctes, refus sur {@code variantes}. */
    private Map<RepasDuCycle, VariantesRepas> variantesApres(RepasDuCycle repasDuCycle, VariantesRepas servies) {
        Map<RepasDuCycle, VariantesRepas> apres = new HashMap<>(variantes);
        apres.remove(repasDuCycle);
        if (!servies.estVide()) {
            apres.put(repasDuCycle, servies);
        }
        if (apres.values().stream().flatMap(lues -> lues.parMets().entrySet().stream()).distinct().count() > METS_MAX) {
            throw ValidationEchouee.surLeChamp("variantes", VARIANTES_TROP_NOMBREUSES);
        }
        return apres;
    }

    /**
     * Soumet le cycle à la validation (ADR 0120) sur la version lue.
     *
     * @throws TransitionInvalide si le cycle n'est ni en brouillon ni retourné
     * @throws CycleVide          si aucun repas n'est composé
     * @throws CycleNonConforme   si une règle bloquante est violée
     */
    public void soumettre(RapportControle rapport, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!etat.seSoumet()) {
            throw new TransitionInvalide();
        }
        if (repas.isEmpty()) {
            throw new CycleVide();
        }
        if (rapport.estBloquant()) {
            throw new CycleNonConforme();
        }
        etat = EtatCycle.EN_VALIDATION;
        suivi = new Suivi(suivante, Validation.soumise(modification.auteur(), modification.le()));
    }

    /** Approuve le cycle soumis (gestion de contrats), sur la version lue, par une autre personne que celle qui l'a soumis. */
    public void approuver(Modification modification) {
        decider(EtatCycle.APPROUVE, Optional.empty(), modification);
    }

    /** Retourne le cycle soumis avec un commentaire, sur la version lue, par une autre personne que celle qui l'a soumis. */
    public void retourner(Commentaire commentaire, Modification modification) {
        decider(EtatCycle.RETOURNE, Optional.of(Objects.requireNonNull(commentaire, "commentaire")), modification);
    }

    private void decider(EtatCycle decision, Optional<Commentaire> commentaire, Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!etat.seDecide()) {
            throw new TransitionInvalide();
        }
        if (suivi.validation().estSoumisePar(modification.auteur())) {
            throw new ValidationParLAuteur();
        }
        etat = decision;
        suivi = new Suivi(suivante, suivi.validation().decidee(modification.auteur(), modification.le(), commentaire));
    }

    public boolean contientLeJour(int jour) {
        return planification.duree().contient(jour);
    }

    private void verifierModifiable(int jour) {
        if (!etat.estModifiable()) {
            throw new CycleNonModifiable();
        }
        if (!contientLeJour(jour)) {
            throw ValidationEchouee.surLeChamp("jour", JOUR_HORS_CYCLE);
        }
    }

    public Optional<JourneeThematiqueId> exception(int jour) {
        return Optional.ofNullable(exceptions.get(jour));
    }

    /** Menus tels que les règles et le coût prévisionnel les lisent, variantes servies comprises. */
    public MenusCycle menus() {
        return new MenusCycle(planification.duree(), exceptions.keySet(), repas, variantes);
    }

    /** Variantes servies des mets d'un repas ; aucune s'il n'en a pas. */
    public VariantesRepas variantes(RepasDuCycle repasDuCycle) {
        return variantes.getOrDefault(repasDuCycle, VariantesRepas.AUCUNE);
    }

    public CycleId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Planification planification() {
        return planification;
    }

    public SiteId site() {
        return planification.site();
    }

    public EtatCycle etat() {
        return etat;
    }

    public Revision revision() {
        return suivi.revision();
    }

    public Validation validation() {
        return suivi.validation();
    }

    /** Journées d'exception, par jour du cycle croissant. */
    public SortedMap<Integer, JourneeThematiqueId> exceptions() {
        return Collections.unmodifiableSortedMap(exceptions);
    }

    /** Repas composés, par jour puis par type de repas. */
    public SortedMap<RepasDuCycle, List<RecetteId>> repas() {
        return Collections.unmodifiableSortedMap(repas);
    }

    /** Remplacements faits depuis le chargement, à enregistrer avec le cycle (dans la même transaction). */
    public List<ModificationMenu> modifications() {
        return List.copyOf(modifications);
    }
}

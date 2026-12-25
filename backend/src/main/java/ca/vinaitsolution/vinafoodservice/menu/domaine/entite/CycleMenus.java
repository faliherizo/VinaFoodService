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
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Lignee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Retour;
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
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Cycle de menus d'un site (VF-07b, VF-08) : à partir de son premier jour, les jours du cycle se suivent de 1 à la durée, puis
 * recommencent. Certains jours sont des journées d'exception (EF-19) ; chaque repas de chaque jour a ses choix (EF-18). Le cycle est
 * versionné (ADR 0040) et passe par la validation de la gestion de contrats (ADR 0120) ; chaque remplacement d'un repas est tracé
 * (EF-27) jusqu'à son enregistrement. Un cycle approuvé se modifie par une nouvelle version, qui reprend sa composition (VF-90,
 * ADR 0205) ; s'écarter d'un mets placé par une recommandation exige un motif (EF-27).
 */
public final class CycleMenus {

    public static final String JOUR_HORS_CYCLE = "menu.exception.jour-hors-cycle";
    public static final String METS_TROP_NOMBREUX = "menu.cycle.mets-trop-nombreux";
    public static final String VARIANTE_METS_ABSENT = "menu.variante.mets-absent";
    public static final String VARIANTES_TROP_NOMBREUSES = "menu.cycle.variantes-trop-nombreuses";
    public static final String MOTIF_REQUIS = "menu.repas.motif-requis";
    public static final String CELLULE_HORS_CYCLE = "menu.retour.cellule-hors-cycle";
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
    private final Map<RepasDuCycle, Set<RecetteId>> recommandes = new HashMap<>();
    private Suivi suivi;
    private final List<ModificationMenu> modifications = new ArrayList<>();

    /** Site, nom, durée, premier jour et place dans la suite des versions (VF-90) : fixés à la création. */
    public record Planification(SiteId site, NomCycle nom, DureeCycle duree, LocalDate debut, Lignee lignee) {

        public Planification {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(duree, "duree");
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(lignee, "lignee");
        }

        /** Planification d'une première version. */
        public Planification(SiteId site, NomCycle nom, DureeCycle duree, LocalDate debut) {
            this(site, nom, duree, debut, Lignee.PREMIERE);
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

    /**
     * Ce que l'on sait des mets de chaque repas, au-delà de leurs choix : leur variante servie (VF-89) et ceux qu'une recommandation
     * acceptée y a placés (VF-90).
     */
    public record DetailsRepas(Map<RepasDuCycle, VariantesRepas> variantes, Map<RepasDuCycle, Set<RecetteId>> recommandes) {

        public static final DetailsRepas AUCUN = new DetailsRepas(Map.of(), Map.of());

        public DetailsRepas {
            variantes = Map.copyOf(variantes);
            Map<RepasDuCycle, Set<RecetteId>> copies = new HashMap<>();
            recommandes.forEach((repasDuCycle, mets) -> copies.put(repasDuCycle, Set.copyOf(mets)));
            recommandes = Map.copyOf(copies);
        }

        /** Variantes servies, sans mets recommandé. */
        public DetailsRepas(Map<RepasDuCycle, VariantesRepas> variantes) {
            this(variantes, Map.of());
        }
    }

    /** État, journées d'exception (jour du cycle → journée thématique), repas composés, détails de leurs mets et suivi. */
    public record Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions, Map<RepasDuCycle, List<RecetteId>> repas,
                          DetailsRepas details, Suivi suivi) {

        public Contenu {
            Objects.requireNonNull(etat, "etat");
            exceptions = Map.copyOf(exceptions);
            repas = Map.copyOf(repas);
            Objects.requireNonNull(details, "details");
            Objects.requireNonNull(suivi, "suivi");
        }

        /** Contenu dont chaque mets est servi selon sa composition prévue. */
        public Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions, Map<RepasDuCycle, List<RecetteId>> repas, Suivi suivi) {
            this(etat, exceptions, repas, DetailsRepas.AUCUN, suivi);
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
        contenu.details().variantes().forEach((repasDuCycle, servies) -> {
            VariantesRepas gardees = servies.restreintes(this.repas.getOrDefault(repasDuCycle, List.of()));
            if (!gardees.estVide()) {
                this.variantes.put(repasDuCycle, gardees);
            }
        });
        contenu.details().recommandes().forEach((repasDuCycle, mets) -> {
            Set<RecetteId> gardes = new LinkedHashSet<>(mets);
            gardes.retainAll(this.repas.getOrDefault(repasDuCycle, List.of()));
            if (!gardes.isEmpty()) {
                this.recommandes.put(repasDuCycle, Set.copyOf(gardes));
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
     * seule une variante change. Écarter un mets placé par une recommandation exige un motif, tracé avec les mets écartés (VF-90).
     *
     * @throws ValidationEchouee sur {@code variantes} si une variante vise un mets absent des choix, ou au-delà de {@value #METS_MAX}
     *                           variantes distinctes dans le cycle ; sur {@code motif} si un mets recommandé est écarté sans motif ; et
     *                           comme {@link #composer(RepasDuCycle, ChoixRepas, Optional, Modification)}
     */
    public ModificationMenu composer(RepasDuCycle repasDuCycle, Composition composition, Optional<Motif> motif, Modification modification) {
        return remplacer(repasDuCycle, composition, new Remplacement(motif, Optional.empty()), modification);
    }

    /**
     * Accepte une recommandation (VF-19) : les choix du repas deviennent ceux de la proposition, les mets restés gardent leur variante
     * servie, et le mets proposé est désormais « recommandé » (VF-90) ; suivre une recommandation n'exige pas de motif. Tracé (EF-27).
     */
    public ModificationMenu accepter(RepasDuCycle repasDuCycle, ChoixRepas choix, Remplacement recommandation, Modification modification) {
        return remplacer(repasDuCycle, new Composition(choix, variantes.getOrDefault(repasDuCycle, VariantesRepas.AUCUNE)
                .restreintes(choix.mets())), recommandation, modification);
    }

    /** Motif d'un remplacement et, pour une recommandation acceptée, le mets qu'elle place au repas. */
    public record Remplacement(Optional<Motif> motif, Optional<RecetteId> recommande) {

        public Remplacement {
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(recommande, "recommande");
        }

        /** Remplacement par une recommandation acceptée qui place ce mets au repas. */
        public static Remplacement recommandation(RecetteId recommande, Optional<Motif> motif) {
            return new Remplacement(motif, Optional.of(recommande));
        }
    }

    private ModificationMenu remplacer(RepasDuCycle repasDuCycle, Composition composition, Remplacement remplacement,
                                       Modification modification) {
        verifierModifiable(repasDuCycle.jour());
        ChoixRepas choix = composition.choix();
        if (!choix.mets().containsAll(composition.variantes().parMets().keySet())) {
            throw ValidationEchouee.surLeChamp("variantes", VARIANTE_METS_ABSENT);
        }
        Set<RecetteId> ecartes = ecartes(repasDuCycle, choix);
        if (remplacement.recommande().isEmpty() && !ecartes.isEmpty() && remplacement.motif().isEmpty()) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_REQUIS);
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
        recommander(repasDuCycle, choix, remplacement.recommande());
        suivi = new Suivi(suivante, suivi.validation());
        ModificationMenu trace = new ModificationMenu(repasDuCycle, new ModificationMenu.Changement(avant, choix.mets(), variantesAvant,
                composition.variantes(), ecartes), remplacement.motif(), new Acte(modification.auteur(), modification.le()));
        modifications.add(trace);
        return trace;
    }

    /** Mets recommandés du repas que ces choix écartent. */
    private Set<RecetteId> ecartes(RepasDuCycle repasDuCycle, ChoixRepas choix) {
        Set<RecetteId> ecartes = new LinkedHashSet<>(recommandes.getOrDefault(repasDuCycle, Set.of()));
        choix.mets().forEach(ecartes::remove);
        return ecartes;
    }

    /** Mets recommandés du repas recomposé : ceux qui y restent, et le mets proposé d'une recommandation acceptée. */
    private void recommander(RepasDuCycle repasDuCycle, ChoixRepas choix, Optional<RecetteId> recommande) {
        Set<RecetteId> gardes = new LinkedHashSet<>(recommandes.getOrDefault(repasDuCycle, Set.of()));
        recommande.ifPresent(gardes::add);
        gardes.retainAll(choix.mets());
        if (gardes.isEmpty()) {
            recommandes.remove(repasDuCycle);
        } else {
            recommandes.put(repasDuCycle, Set.copyOf(gardes));
        }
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

    /** Approuve le cycle soumis, sans règle figée (cycle approuvé sans règle applicable connue). */
    public void approuver(Modification modification) {
        approuver(new ReglesFigees(modification.le(), List.of()), modification);
    }

    /**
     * Approuve le cycle soumis (gestion de contrats), sur la version lue, par une autre personne que celle qui l'a soumis ; les règles
     * qui l'ont validé sont figées avec lui (VF-90, ADR 0205).
     */
    public void approuver(ReglesFigees regles, Modification modification) {
        Objects.requireNonNull(regles, "regles");
        Revision suivante = verifierDecision(modification);
        etat = EtatCycle.APPROUVE;
        suivi = new Suivi(suivante, suivi.validation().approuvee(new Acte(modification.auteur(), modification.le()), regles));
    }

    /** Retourne le cycle soumis avec un commentaire général, sur la version lue, par une autre personne que celle qui l'a soumis. */
    public void retourner(Commentaire commentaire, Modification modification) {
        retourner(Retour.general(Objects.requireNonNull(commentaire, "commentaire")), modification);
    }

    /**
     * Retourne le cycle soumis pour correction, avec un commentaire général ou par cellule (VF-90), sur la version lue, par une autre
     * personne que celle qui l'a soumis.
     *
     * @throws ValidationEchouee sur {@code commentaires} si une cellule commentée vise un jour hors du cycle
     */
    public void retourner(Retour retour, Modification modification) {
        if (retour.cellules().keySet().stream().anyMatch(cellule -> !contientLeJour(cellule.jour()))) {
            throw ValidationEchouee.surLeChamp("commentaires", CELLULE_HORS_CYCLE);
        }
        Revision suivante = verifierDecision(modification);
        etat = EtatCycle.RETOURNE;
        suivi = new Suivi(suivante, suivi.validation().retournee(new Acte(modification.auteur(), modification.le()), retour));
    }

    private Revision verifierDecision(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!etat.seDecide()) {
            throw new TransitionInvalide();
        }
        if (suivi.validation().estSoumisePar(modification.auteur())) {
            throw new ValidationParLAuteur();
        }
        return suivante;
    }

    /**
     * Nouvelle version de ce cycle approuvé (VF-90, ADR 0205) : un brouillon sous un autre identifiant, au même site, de même nom,
     * durée et premier jour, qui reprend journées d'exception, repas, variantes servies et mets recommandés, et garde le lien vers
     * celui-ci ; créé par cet acte, jamais soumis. Ce cycle reste approuvé (et publié) jusqu'à l'approbation de la nouvelle version.
     *
     * @throws TransitionInvalide si ce cycle n'est pas approuvé
     */
    public CycleMenus nouvelleVersion(CycleId nouvelle, Acte acte) {
        if (!etat.seReprend()) {
            throw new TransitionInvalide();
        }
        Planification reprise = new Planification(planification.site(), planification.nom(), planification.duree(),
                planification.debut(), planification.lignee().suivante(id, acte));
        return new CycleMenus(nouvelle, locataire, reprise, new Contenu(EtatCycle.BROUILLON, exceptions, repas,
                new DetailsRepas(variantes, recommandes), new Suivi(Revision.initiale(acte.par(), acte.le()), Validation.AUCUNE)));
    }

    /**
     * Ce cycle approuvé est remplacé par sa nouvelle version, approuvée à son tour (VF-90) : il reste consultable mais n'est plus
     * publié ; sur la version lue.
     *
     * @throws TransitionInvalide si ce cycle n'est pas approuvé
     */
    public void remplacer(Modification modification) {
        Revision suivante = suivi.revision().succeder(modification);
        if (!etat.seReprend()) {
            throw new TransitionInvalide();
        }
        etat = EtatCycle.REMPLACE;
        suivi = new Suivi(suivante, suivi.validation());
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

    /** Mets d'un repas placés par une recommandation acceptée et qui y sont restés (VF-90) ; aucun s'il n'en a pas. */
    public Set<RecetteId> recommandes(RepasDuCycle repasDuCycle) {
        return recommandes.getOrDefault(repasDuCycle, Set.of());
    }

    /** Variantes servies et mets recommandés de tous les repas. */
    public DetailsRepas details() {
        return new DetailsRepas(variantes, recommandes);
    }

    /** Place du cycle dans la suite de ses versions (VF-90). */
    public Lignee lignee() {
        return planification.lignee();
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

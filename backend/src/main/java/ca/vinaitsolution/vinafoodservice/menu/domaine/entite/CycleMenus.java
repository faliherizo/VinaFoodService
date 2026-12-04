package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Cycle de menus d'un site (VF-07b) : à partir de son premier jour, les jours du cycle se suivent de 1 à la durée, puis
 * recommencent. Certains jours du cycle sont des journées d'exception convenues avec le site (EF-19).
 */
public final class CycleMenus {

    public static final String JOUR_HORS_CYCLE = "menu.exception.jour-hors-cycle";

    private final CycleId id;
    private final LocataireId locataire;
    private final Planification planification;
    private final EtatCycle etat;
    private final SortedMap<Integer, JourneeThematiqueId> exceptions = new TreeMap<>();

    /** Site, nom, durée et premier jour : fixés à la création. */
    public record Planification(SiteId site, NomCycle nom, DureeCycle duree, LocalDate debut) {

        public Planification {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(duree, "duree");
            Objects.requireNonNull(debut, "debut");
        }
    }

    /** État et journées d'exception (jour du cycle → journée thématique). */
    public record Contenu(EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions) {

        public Contenu {
            Objects.requireNonNull(etat, "etat");
            exceptions = Map.copyOf(exceptions);
        }
    }

    public CycleMenus(CycleId id, LocataireId locataire, Planification planification, Contenu contenu) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.planification = Objects.requireNonNull(planification, "planification");
        this.etat = contenu.etat();
        this.exceptions.putAll(contenu.exceptions());
    }

    /** Nouveau cycle, en brouillon, sans journée d'exception (VF-07b, CA-6). */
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

    /** Journées d'exception, par jour du cycle croissant. */
    public SortedMap<Integer, JourneeThematiqueId> exceptions() {
        return Collections.unmodifiableSortedMap(exceptions);
    }
}

package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catégories soumises à conservation (MT-08 b et c, ADR 0105) : stratégies du code, chacune avec sa famille et les bornes de sa durée
 * active en jours. Une catégorie de preuve garde au moins un an. Toute nouvelle catégorie exige aussi sa branche dans
 * {@code retention.archiver}, dans la liste de {@code retention.disposer}, et dans {@code retention.purger} si elle peut être détruite
 * directement (ADR 0015, ADR 0031). Une catégorie peut porter une durée par défaut, appliquée tant que le tenant n'a pas fixé la
 * sienne : c'est le cas du journal des accès (deux ans), journal de preuve qui ne doit ni disparaître avant un an ni croître sans fin,
 * des avis d'alertes (90 jours, VF-56, ADR 0184), qui sans purge s'accumuleraient pour chaque abonné, et du journal des saisies
 * (deux ans, VF-83, hypothèse de travail sur Q-38), qui nomme l'auteur de chaque saisie par son sujet.
 */
public enum CategorieRetention {
    /** Événements de sécurité clos (incident) : preuve protégée, l'échéance court depuis la clôture. */
    EVENEMENTS_SECURITE(FamilleConservation.SECURITE, 365, 3650),
    NOTIFICATIONS(FamilleConservation.ADMINISTRATIVE, 30, 3650),
    CONSULTATIONS_SENSIBLES(FamilleConservation.AUDIT, 365, 3650),
    JOURNAL_ACCES(FamilleConservation.AUDIT, 365, 3650, 730),
    /** Avis d'alertes du module pilotage, lus ou non : l'échéance court depuis l'émission. */
    AVIS_ALERTES(FamilleConservation.ADMINISTRATIVE, 7, 730, 90),
    /** Journal des saisies du module audit (VF-31, ADR 0156) : l'échéance court depuis l'instant de la saisie. */
    JOURNAL_SAISIES(FamilleConservation.AUDIT, 365, 3650, 730);

    /** Bornes de la durée d'archivage, toutes catégories. */
    public static final int ARCHIVAGE_MINIMUM = 30;
    public static final int ARCHIVAGE_MAXIMUM = 36_500;

    private final FamilleConservation famille;
    private final int minimum;
    private final int maximum;
    private final Optional<Integer> parDefaut;

    CategorieRetention(FamilleConservation famille, int minimum, int maximum) {
        this.famille = famille;
        this.minimum = minimum;
        this.maximum = maximum;
        this.parDefaut = Optional.empty();
    }

    CategorieRetention(FamilleConservation famille, int minimum, int maximum, int parDefaut) {
        this.famille = famille;
        this.minimum = minimum;
        this.maximum = maximum;
        this.parDefaut = Optional.of(parDefaut);
    }

    /** Durée active appliquée sans choix du tenant ; vide : rien ne quitte les données actives sans durée fixée. */
    public Optional<Integer> parDefaut() {
        return parDefaut;
    }

    public FamilleConservation famille() {
        return famille;
    }

    public int minimum() {
        return minimum;
    }

    public int maximum() {
        return maximum;
    }

    public boolean admet(int jours) {
        return jours >= minimum && jours <= maximum;
    }

    public static boolean admetArchivage(int jours) {
        return jours >= ARCHIVAGE_MINIMUM && jours <= ARCHIVAGE_MAXIMUM;
    }

    public static Optional<CategorieRetention> parNom(String nom) {
        return Arrays.stream(values()).filter(categorie -> categorie.name().equals(nom)).findFirst();
    }
}

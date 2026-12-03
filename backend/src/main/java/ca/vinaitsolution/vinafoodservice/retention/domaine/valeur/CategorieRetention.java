package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catégories soumises à conservation (MT-08 b et c) : stratégies du code, chacune avec sa famille et les bornes de sa durée active en
 * jours. Une catégorie de preuve ou clinique garde au moins un an. Toute nouvelle catégorie exige aussi sa branche dans
 * {@code retention.archiver} (et {@code retention.purger} si elle peut être détruite directement) — ADR 0015, ADR 0031. Une
 * catégorie peut porter une durée par défaut, appliquée tant que le tenant n'a pas fixé la sienne : c'est le cas des messages
 * restés en quarantaine (VM-04, Loi 25 : un an, 10_securite.md), qui portent un contenu chiffré à ne pas garder indéfiniment, et
 * du journal des accès (VM-06, 10_securite.md : deux ans), journal de preuve qui ne doit ni disparaître avant un an ni croître sans fin.
 */
public enum CategorieRetention {
    TRACES_MESSAGES(FamilleConservation.ADMINISTRATIVE, 30, 3650),
    QUARANTAINE_MESSAGES(FamilleConservation.ADMINISTRATIVE, 30, 3650, 365),
    NOTIFICATIONS(FamilleConservation.ADMINISTRATIVE, 30, 3650),
    CONSULTATIONS_SENSIBLES(FamilleConservation.AUDIT, 365, 3650),
    JOURNAL_ACCES(FamilleConservation.AUDIT, 365, 3650, 730),
    SEJOURS_CLOS(FamilleConservation.CLINIQUE, 365, 36_500),
    /** Interventions et leur historique (VM-12, ADR 0052) : dossier clinique, échéance à la dernière activité. */
    INTERVENTIONS(FamilleConservation.CLINIQUE, 365, 36_500);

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

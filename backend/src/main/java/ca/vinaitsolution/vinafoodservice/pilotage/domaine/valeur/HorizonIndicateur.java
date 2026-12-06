package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Horizon temporel d'un indicateur (ADR 0141) : la période du profil (comparable à la précédente), le jour même, ou l'état à
 * l'instant de la lecture (stock, commandes, cycles en attente).
 */
public enum HorizonIndicateur {
    PERIODE,
    JOUR,
    INSTANT;

    /** Seul un indicateur de période se compare à la période précédente. */
    public boolean estComparable() {
        return this == PERIODE;
    }
}

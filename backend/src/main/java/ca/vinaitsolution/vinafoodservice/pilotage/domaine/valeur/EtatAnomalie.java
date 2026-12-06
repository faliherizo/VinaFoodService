package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * État d'une anomalie pour le tenant (EF-63, maquette 24) : à examiner (aucun traitement), prise en charge, justifiée (la valeur est
 * exacte, motif obligatoire) ou exclue des calculs (la donnée reste, mais l'anomalie est reconnue comme faussant les analyses,
 * motif obligatoire). Le dernier traitement fait l'état.
 */
public enum EtatAnomalie {
    A_EXAMINER,
    PRISE_EN_CHARGE,
    JUSTIFIEE,
    EXCLUE;

    /** Encore à régler : à examiner ou prise en charge. */
    public boolean estOuverte() {
        return this == A_EXAMINER || this == PRISE_EN_CHARGE;
    }

    /** Une décision qui clôt l'examen exige un motif. */
    public boolean exigeMotif() {
        return !estOuverte();
    }
}

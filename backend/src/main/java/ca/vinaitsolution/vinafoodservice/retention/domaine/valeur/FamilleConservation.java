package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

/**
 * Famille de conservation (MT-08 c, A-4) : clinique, surveillance VinaFoodService, administrative, audit. Les familles clinique et surveillance sont
 * toujours archivées au terme de leur durée active, et leur disposition exige l'approbation d'une autre personne (ADR 0031).
 */
public enum FamilleConservation {
    CLINIQUE(true),
    SURVEILLANCE(true),
    ADMINISTRATIVE(false),
    AUDIT(false);

    private final boolean estProtegee;

    FamilleConservation(boolean estProtegee) {
        this.estProtegee = estProtegee;
    }

    /** Vrai : toujours archivée, disposition approuvée seulement. */
    public boolean estProtegee() {
        return estProtegee;
    }
}

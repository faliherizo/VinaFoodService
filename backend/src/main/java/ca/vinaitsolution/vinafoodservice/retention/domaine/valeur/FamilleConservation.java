package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

/**
 * Famille de conservation (ADR 0031, ADR 0105). Une famille protégée est toujours archivée au terme de sa durée active, et sa
 * disposition exige l'approbation d'une autre personne : c'est le cas des preuves d'incident de sécurité. Les familles des modules
 * alimentaires (traçabilité des denrées, pièces financières) s'ajoutent avec leur story.
 */
public enum FamilleConservation {
    SECURITE(true),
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

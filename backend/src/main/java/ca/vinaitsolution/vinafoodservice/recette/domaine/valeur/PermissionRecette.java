package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Permissions définies par le module recette (ADR 0007) : attribuables par les rôles du tenant. */
public enum PermissionRecette {
    LIRE("recette.lire"),
    /** Créer un mets et modifier sa fiche. */
    ECRIRE("recette.ecrire"),
    /** Ouvrir et modifier un brouillon (proposition du chef). */
    PROPOSER("recette.proposer"),
    /** Activer un brouillon : exige la portée de tout le tenant. */
    APPROUVER("recette.approuver");

    private final String code;

    PermissionRecette(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

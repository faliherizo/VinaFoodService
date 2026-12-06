package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/** Rôles pour lesquels le tenant désigne un catalogue de son référentiel (ADR 0005) : aucun catalogue n'est nommé dans le code. */
public enum RoleReference {
    MOTIFS_AJUSTEMENT("inventaire.motifs-ajustement"),
    PERIODICITES("inventaire.periodicites"),
    /** Durées de conservation d'un produit congelé (VF-12, ADR 0133) : le code de chaque valeur est une période ISO 8601. */
    DUREES_CONSERVATION("inventaire.durees-conservation"),
    UNITES("catalogue.unites");

    private final String code;

    RoleReference(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

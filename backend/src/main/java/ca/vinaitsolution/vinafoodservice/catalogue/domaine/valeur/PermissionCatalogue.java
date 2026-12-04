package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

/** Permissions définies par le module catalogue (ADR 0007) : attribuables par les rôles du tenant. */
public enum PermissionCatalogue {
    LIRE("catalogue.lire"),
    ECRIRE("catalogue.ecrire");

    private final String code;

    PermissionCatalogue(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

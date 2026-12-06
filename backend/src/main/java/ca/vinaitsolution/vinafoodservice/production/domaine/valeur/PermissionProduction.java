package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

/** Permissions définies par le module production (ADR 0007) : attribuables par les rôles du tenant, par portée (ADR 0101). */
public enum PermissionProduction {
    LIRE("production.lire"),
    ENREGISTRER("production.enregistrer"),
    PARAMETRER("production.parametrer");

    private final String code;

    PermissionProduction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

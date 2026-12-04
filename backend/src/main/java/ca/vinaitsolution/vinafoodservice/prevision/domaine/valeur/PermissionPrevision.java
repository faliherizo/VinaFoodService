package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Permissions définies par le module prevision (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionPrevision {
    LIRE("prevision.lire"),
    ECRIRE("prevision.ecrire");

    private final String code;

    PermissionPrevision(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

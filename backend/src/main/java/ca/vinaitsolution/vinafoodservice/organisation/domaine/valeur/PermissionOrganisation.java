package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

/** Permissions définies par le module organisation (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionOrganisation {
    LIRE("organisation.lire"),
    ADMINISTRER("organisation.administrer");

    private final String code;

    PermissionOrganisation(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

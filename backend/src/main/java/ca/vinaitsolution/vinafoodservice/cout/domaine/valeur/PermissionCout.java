package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

/** Permissions définies par le module coût (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionCout {
    LIRE("cout.lire"),
    ECRIRE("cout.ecrire");

    private final String code;

    PermissionCout(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

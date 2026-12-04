package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/** Permissions définies par le module menu (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionMenu {
    LIRE("menu.lire"),
    ECRIRE("menu.ecrire");

    private final String code;

    PermissionMenu(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

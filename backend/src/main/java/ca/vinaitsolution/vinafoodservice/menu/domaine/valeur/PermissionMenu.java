package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/** Permissions définies par le module menu (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionMenu {
    LIRE("menu.lire"),
    ECRIRE("menu.ecrire"),
    /** Approuver ou retourner un cycle soumis (gestion de contrats, ADR 0120). */
    VALIDER("menu.valider"),
    /** Règles de composition et familles des mets, sur tout le tenant (ADR 0119). */
    CONFIGURER("menu.configurer"),
    /** Menu du jour d'un site, rien d'autre : le résident (VF-42, ADR 0170). */
    CONSULTER_JOUR("menu.consulter-jour");

    private final String code;

    PermissionMenu(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

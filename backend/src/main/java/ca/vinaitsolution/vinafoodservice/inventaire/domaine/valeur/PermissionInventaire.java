package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/** Permissions définies par le module inventaire (ADR 0007) : attribuables par les rôles du tenant, par portée (ADR 0101). */
public enum PermissionInventaire {
    LIRE("inventaire.lire"),
    ECRIRE("inventaire.ecrire"),
    CONFIGURER("inventaire.configurer");

    private final String code;

    PermissionInventaire(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

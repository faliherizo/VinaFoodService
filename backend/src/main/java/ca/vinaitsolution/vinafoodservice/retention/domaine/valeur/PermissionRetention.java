package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

/** Permissions du module de rétention (ADR 0007) : fixer les durées et disposer, consulter le registre ; consulter l'archive (MT-08 c). */
public enum PermissionRetention {
    ADMINISTRER("retention.administrer"),
    ARCHIVES_LIRE("retention.archives.lire");

    private final String code;

    PermissionRetention(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

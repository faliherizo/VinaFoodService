package ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur;

/** Permission de l'export complet du tenant (ADR 0007) : demander l'archive, consulter le registre des exports. */
public enum PermissionPortabilite {
    EXPORTER("portabilite.exporter");

    private final String code;

    PermissionPortabilite(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

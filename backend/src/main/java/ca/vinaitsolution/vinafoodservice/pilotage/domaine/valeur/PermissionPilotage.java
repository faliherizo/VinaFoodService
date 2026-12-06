package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/** Permissions définies par le module pilotage (ADR 0007) : attribuables par les rôles du tenant, par portée (ADR 0101). */
public enum PermissionPilotage {
    LIRE("pilotage.lire"),
    /** Seuils et activation des alertes, niveaux critiques des denrées (EF-47) : tout le tenant. */
    CONFIGURER_ALERTES("pilotage.alertes.configurer");

    private final String code;

    PermissionPilotage(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

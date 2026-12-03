package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

/** Permission des événements de sécurité (ADR 0007) : seuils, registre, rubriques, clôture. */
public enum PermissionIncident {
    GERER("securite.evenements.gerer");

    private final String code;

    PermissionIncident(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

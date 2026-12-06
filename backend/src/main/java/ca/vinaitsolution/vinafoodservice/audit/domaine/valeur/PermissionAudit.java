package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

/** Permissions du journal de configuration (MT-05, ADR 0007) : consulter et vérifier, exporter la preuve. */
public enum PermissionAudit {
    CONFIGURATION_LIRE("audit.configuration.lire"),
    CONFIGURATION_EXPORTER("audit.configuration.exporter"),
    CONSULTATIONS_LIRE("audit.consultations.lire"),
    /** Journal des saisies opérationnelles (EF-62), sur les sites de la portée. */
    SAISIES_LIRE("audit.saisies.lire"),
    /** Auteur d'une saisie nommé plutôt que réduit à ses rôles (EF-62) : tout le tenant. */
    SAISIES_IDENTIFIER("audit.saisies.identifier"),
    PREUVES_EXPORTER("audit.preuves.exporter");

    private final String code;

    PermissionAudit(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

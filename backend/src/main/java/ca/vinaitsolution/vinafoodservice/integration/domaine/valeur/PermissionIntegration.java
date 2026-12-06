package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/** Permissions définies par le module integration (ADR 0007), attribuables par les rôles du tenant. */
public enum PermissionIntegration {
    /** Consulter les lots de reprise, leurs rapports et les gabarits. */
    LIRE("integration.lire"),
    /** Valider et appliquer (ou rejouer) un lot de reprise : fonction administrative (ADR 0111). */
    REPRENDRE("integration.reprendre");

    private final String code;

    PermissionIntegration(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

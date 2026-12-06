package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/** Permissions définies par le module integration (ADR 0007), attribuables par les rôles du tenant. */
public enum PermissionIntegration {
    /** Consulter les lots de reprise, leurs rapports et les gabarits ; les connecteurs, le journal des échanges, les envois et les avis. */
    LIRE("integration.lire"),
    /** Valider et appliquer (ou rejouer) un lot de reprise : fonction administrative (ADR 0111). */
    REPRENDRE("integration.reprendre"),
    /** Régler les connecteurs fournisseurs et les hôtes autorisés, tirer les prix, essayer, relancer un envoi : administrative. */
    CONNECTER("integration.connecter"),
    /** Consulter les avis de livraison des commandes de ses sites et leurs écarts (réception, VF-10). */
    LIRE_AVIS("integration.avis.lire");

    private final String code;

    PermissionIntegration(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/** Permissions définies par le module approvisionnement (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionApprovisionnement {
    LIRE("approvisionnement.lire"),
    ECRIRE("approvisionnement.ecrire"),
    VALIDER("approvisionnement.valider"),
    CONFIGURER("approvisionnement.configurer"),
    /** Réception des commandes envoyées : constater, attester (VF-10). */
    RECEVOIR("approvisionnement.recevoir");

    private final String code;

    PermissionApprovisionnement(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

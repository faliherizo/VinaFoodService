package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

/**
 * Permissions du module synchronisation : télécharger les données d'un site et rejouer les saisies de la tablette (VF-15) ; régler la
 * durée de vie hors ligne du tenant, fonction administrative (VF-40).
 */
public enum PermissionSynchronisation {
    SYNCHRONISER("synchronisation.synchroniser"),
    PARAMETRER("synchronisation.parametrer");

    private final String code;

    PermissionSynchronisation(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

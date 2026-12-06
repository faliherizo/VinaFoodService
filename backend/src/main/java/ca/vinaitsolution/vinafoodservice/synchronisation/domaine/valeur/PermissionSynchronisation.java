package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

/** Permission du module synchronisation (VF-15) : télécharger les données d'un site et rejouer les saisies de la tablette. */
public enum PermissionSynchronisation {
    SYNCHRONISER("synchronisation.synchroniser");

    private final String code;

    PermissionSynchronisation(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

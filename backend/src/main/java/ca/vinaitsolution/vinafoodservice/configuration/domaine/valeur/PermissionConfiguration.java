package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

/** Permission du module configuration (ADR 0007) : composer le tableau de bord et définir
 * les formulaires, publier un formulaire (MT-06 b). */
public enum PermissionConfiguration {
    ADMINISTRER("configuration.administrer"),
    PUBLIER_FORMULAIRE("configuration.formulaire.publier");

    private final String code;

    PermissionConfiguration(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

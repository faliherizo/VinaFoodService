package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

/**
 * Permissions définies par le module tarification (ADR 0007) : attribuables par les rôles du tenant. Charger une liste n'est pas
 * l'examiner : qui charge ne s'accepte pas lui-même (séparation des tâches, VF-03).
 */
public enum PermissionTarification {
    LIRE("tarification.lire"),
    CHARGER("tarification.charger"),
    ECRIRE("tarification.ecrire");

    private final String code;

    PermissionTarification(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

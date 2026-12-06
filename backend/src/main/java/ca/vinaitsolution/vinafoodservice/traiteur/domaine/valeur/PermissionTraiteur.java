package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

/**
 * Permissions définies par le service de traiteur (ADR 0007), attribuables par les rôles du tenant et limitées par la portée
 * d'organisation (ADR 0101) : le résident demande, le chef examine, le gérant et le conseiller lisent, l'administration paramètre.
 */
public enum PermissionTraiteur {
    DEMANDER("traiteur.demander"),
    LIRE("traiteur.lire"),
    EXAMINER("traiteur.examiner"),
    PARAMETRER("traiteur.parametrer");

    private final String code;

    PermissionTraiteur(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

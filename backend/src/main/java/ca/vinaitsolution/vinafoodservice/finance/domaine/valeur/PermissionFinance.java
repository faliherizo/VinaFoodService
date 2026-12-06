package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/** Permissions définies par le module finance (ADR 0007) : attribuables par les rôles du tenant, par portée (ADR 0101). */
public enum PermissionFinance {
    LIRE("finance.lire"),
    TRANSFERER("finance.transferer"),
    APPROUVER("finance.approuver"),
    PARAMETRER("finance.parametrer");

    private final String code;

    PermissionFinance(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

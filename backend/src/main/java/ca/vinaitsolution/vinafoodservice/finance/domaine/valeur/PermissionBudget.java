package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Permissions des budgets et de l'information financière (VF-22 ; ADR 0007) : lire les budgets, leur consommation, le journal, les
 * comptes à payer et le prévisionnel ; saisir un budget (brouillon) et un débours ; approuver un budget ; saisir le prévisionnel
 * hebdomadaire d'un site (gérant du prestataire). Attribuables par les rôles du tenant, par portée (ADR 0101).
 */
public enum PermissionBudget {
    LIRE("finance.budget.lire"),
    SAISIR("finance.budget.saisir"),
    APPROUVER("finance.budget.approuver"),
    PREVISIONNEL("finance.previsionnel.saisir");

    private final String code;

    PermissionBudget(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

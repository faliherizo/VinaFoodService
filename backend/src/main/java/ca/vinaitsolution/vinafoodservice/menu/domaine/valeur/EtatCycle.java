package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Machine d'états d'un cycle (ADR 0120, libellés traduits par i18n) : brouillon → en validation → approuvé ou retourné ; un cycle
 * retourné se corrige puis se soumet de nouveau. Seuls le brouillon et le cycle retourné se modifient.
 */
public enum EtatCycle {
    BROUILLON,
    EN_VALIDATION,
    APPROUVE,
    RETOURNE;

    public boolean estModifiable() {
        return this == BROUILLON || this == RETOURNE;
    }

    public boolean seSoumet() {
        return estModifiable();
    }

    public boolean seDecide() {
        return this == EN_VALIDATION;
    }
}

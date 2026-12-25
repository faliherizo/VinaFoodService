package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Machine d'états d'un cycle (ADR 0120, 0205 ; libellés traduits par i18n) : brouillon → en validation → approuvé ou retourné ; un
 * cycle retourné se corrige puis se soumet de nouveau. Seuls le brouillon et le cycle retourné se modifient. Un cycle approuvé se
 * modifie par une nouvelle version ; quand celle-ci est approuvée, il est remplacé (consultable, plus publié).
 */
public enum EtatCycle {
    BROUILLON,
    EN_VALIDATION,
    APPROUVE,
    RETOURNE,
    REMPLACE;

    public boolean estModifiable() {
        return this == BROUILLON || this == RETOURNE;
    }

    public boolean seSoumet() {
        return estModifiable();
    }

    public boolean seDecide() {
        return this == EN_VALIDATION;
    }

    /** Seul un cycle approuvé reçoit une nouvelle version, puis est remplacé par elle. */
    public boolean seReprend() {
        return this == APPROUVE;
    }
}

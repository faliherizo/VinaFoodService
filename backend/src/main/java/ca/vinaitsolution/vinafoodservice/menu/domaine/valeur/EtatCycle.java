package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Machine d'états d'un cycle (invariant du domaine, libellés traduits par i18n) : un cycle naît en brouillon ; la validation par
 * la gestion de contrats et la publication aux chefs arrivent avec VF-08. Seul un brouillon se modifie.
 */
public enum EtatCycle {
    BROUILLON,
    VALIDE,
    PUBLIE;

    public boolean estModifiable() {
        return this == BROUILLON;
    }
}

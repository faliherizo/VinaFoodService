package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Les règles de composition actives admettent-elles ces menus (ADR 0143) ? Une recommandation n'est proposée que si elle n'ajoute
 * aucune violation bloquante.
 */
@FunctionalInterface
public interface Admission {

    Admission TOUT = menus -> true;

    boolean admet(MenusCycle apres);
}

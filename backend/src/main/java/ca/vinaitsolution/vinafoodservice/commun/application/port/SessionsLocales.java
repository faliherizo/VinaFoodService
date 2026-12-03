package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Sessions ouvertes par compte local (module identite, ADR 0039) : une session n'est valable que pour la génération en vigueur. */
public interface SessionsLocales {

    /**
     * Le compte de ce sujet pour cette méthode ({@code locale} ou {@code annuaire}, ADR 0045) existe-t-il, avec cette génération ?
     * Faux dès que le mot de passe a changé ou que la personne s'est déconnectée depuis l'ouverture de la session, si le compte a
     * disparu ou si la méthode n'est plus active dans le tenant.
     */
    boolean estEnVigueur(LocataireId locataire, String sujet, String methode, int generation);
}

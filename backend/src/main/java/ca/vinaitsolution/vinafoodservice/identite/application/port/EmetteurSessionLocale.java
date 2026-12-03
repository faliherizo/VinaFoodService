package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

/**
 * Émission d'une session de la plateforme (ADR 0039, ADR 0045) : identité seule, aucune permission ; méthode (compte local ou
 * annuaire), génération du compte de cette méthode, second facteur vérifié et instant d'authentification joints. L'échéance est la plus proche
 * de l'inactivité et de la durée absolue (plateforme, resserrée par le tenant).
 */
public interface EmetteurSessionLocale {

    SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, AuthentificationSession authentification,
                             PeriodeSession periode);
}

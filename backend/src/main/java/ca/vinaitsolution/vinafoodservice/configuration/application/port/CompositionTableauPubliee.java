package ca.vinaitsolution.vinafoodservice.configuration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionTableauPublieeVue;

/**
 * Port publié aux autres modules (VF-25, VF-52 ; tableaux de bord du pilotage) : la composition du tableau de bord d'une personne —
 * celle du profil de ses rôles (ADR 0180), sinon celle du tenant, sinon celle du logiciel — au plus 12 indicateurs, dans l'ordre.
 * Aucune permission n'est appliquée : le lecteur filtre selon la portée de l'utilisateur.
 */
public interface CompositionTableauPubliee {

    CompositionTableauPublieeVue composition(LocataireId locataire, Acteur acteur);
}

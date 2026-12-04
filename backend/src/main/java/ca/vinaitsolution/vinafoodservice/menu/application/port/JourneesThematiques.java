package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;

import java.util.List;

/**
 * Journées thématiques du tenant : valeurs, retirées comprises, du catalogue qu'il a désigné pour le rôle
 * {@value #ROLE} (couche anticorruption vers referentiel) ; vide sans désignation.
 */
public interface JourneesThematiques {

    String ROLE = "menu.journees-thematiques";

    @ReferentielBorne
    List<JourneeThematiqueVue> journees(LocataireId locataire);
}

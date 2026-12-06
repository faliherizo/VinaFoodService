package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;

import java.time.LocalDate;

/**
 * Port publié aux autres modules (VF-09, besoins de l'approvisionnement) : les présences prévues d'un site, repas par repas, par la
 * stratégie du tenant (VF-16, ADR 0104). Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne. Un site inconnu
 * ou mal formé, ou une période de plus de {@value #JOURS_MAXIMUM} jours : aucune prévision.
 */
public interface PrevisionsPubliees {

    int JOURS_MAXIMUM = 31;

    PresencesPublieesVue presencesPrevues(LocataireId locataire, String site, LocalDate du, LocalDate au);
}

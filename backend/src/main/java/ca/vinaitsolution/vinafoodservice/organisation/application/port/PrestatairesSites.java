package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié aux autres modules (VF-24) : le prestataire affecté à chaque site un jour donné (affectation commencée ce jour ou
 * avant, pas encore terminée), pour consolider les rapports par prestataire (EF-14). Un site sans prestataire ce jour-là est absent.
 */
public interface PrestatairesSites {

    @ReferentielBorne
    List<PrestataireSiteVue> prestataires(LocataireId locataire, LocalDate jour);
}

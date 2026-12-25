package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Affectations datées des prestataires aux sites qui touchent l'intervalle {@code [du, au]}, lues en une fois pour attribuer chaque
 * fait d'un rapport au prestataire en vigueur à sa date (couche anticorruption vers l'organisation, VF-98, ADR 0207).
 */
public interface PrestatairesPilotage {

    @ReferentielBorne
    List<AffectationPilotageVue> affectations(LocataireId locataire, LocalDate du, LocalDate au);
}

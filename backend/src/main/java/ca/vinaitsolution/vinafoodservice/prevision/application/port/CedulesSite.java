package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié aux autres modules (VF-07) : les cédules d'un site, désigné par son identifiant (UUID textuel). Un identifiant mal
 * formé ou inconnu ne désigne aucun site : listes vides, jamais d'exception. L'appelant borne la période.
 */
public interface CedulesSite {

    /** Cédules en vigueur sur le site ce jour, une par contingent. */
    List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour);

    /** Contingents présents sur le site, jour par jour, du premier au dernier jour inclus. */
    List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au);
}

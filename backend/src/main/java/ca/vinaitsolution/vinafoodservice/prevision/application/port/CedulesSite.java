package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Port publié aux autres modules (VF-07) : les cédules d'un site, désigné par son identifiant (UUID textuel). Un identifiant mal
 * formé ou inconnu ne désigne aucun site : listes vides, jamais d'exception. L'appelant borne la période.
 */
public interface CedulesSite {

    /** Cédules en vigueur sur le site ce jour, une par contingent. */
    List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour);

    /** Contingents présents sur le site, jour par jour, du premier au dernier jour inclus. */
    List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au);

    /**
     * Contingents présents, jour par jour, sur chacun de ces sites, lus en une fois (VF-81, ADR 0163) : pour chaque site bien formé,
     * la même liste que {@link #presences} ; un identifiant mal formé est ignoré.
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; contingents et cédules du tenant (plafonds de 200 et 1 000) lus une fois")
    Map<String, List<JourPresenceVue>> presencesDesSites(LocataireId locataire, Set<String> sites, LocalDate du, LocalDate au);
}

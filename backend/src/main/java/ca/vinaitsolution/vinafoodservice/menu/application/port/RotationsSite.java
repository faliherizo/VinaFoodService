package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CeduleCalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/** Cédules et présences des contingents d'un site (couche anticorruption vers le module prevision). */
public interface RotationsSite {

    /** Cédules en vigueur sur le site ce jour, une par contingent. */
    List<CeduleCalageVue> rotations(LocataireId locataire, SiteId site, LocalDate jour);

    /** Contingents présents sur le site, jour par jour, du premier au dernier jour inclus (période bornée par l'appelant). */
    List<PresencesJourVue> presences(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);
}

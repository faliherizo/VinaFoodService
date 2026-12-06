package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.CoutPortionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Coût par portion d'un mets au site et à la date des prix (couche anticorruption vers le coût de revient, ADR 0116, 0121), pour
 * valoriser une perte au moment de son écriture. Aucune portée n'est appliquée : le montant n'est exposé qu'à qui détient
 * {@value #PERMISSION_LECTURE} sur le site.
 */
public interface CoutsProduction {

    /** Permission de lecture des coûts publiée par le coût de revient. */
    String PERMISSION_LECTURE = "cout.lire";

    /** Vide si le mets n'a pas de version active. */
    Optional<CoutPortionVue> coutParPortion(LocataireId locataire, SiteId site, LocalDate jour, RecetteId recette);
}

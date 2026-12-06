package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutPortionTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Coût par portion des mets au site et à la date des prix (couche anticorruption vers le coût de revient, ADR 0116, 0121). Aucune
 * portée n'est appliquée : le montant n'est exposé qu'à qui détient {@value #PERMISSION_LECTURE} sur le site.
 */
public interface CoutsTraiteur {

    /** Permission de lecture des coûts publiée par le coût de revient. */
    String PERMISSION_LECTURE = "cout.lire";

    /** Un mets sans version active est absent. */
    Map<UUID, CoutPortionTraiteurVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes);
}

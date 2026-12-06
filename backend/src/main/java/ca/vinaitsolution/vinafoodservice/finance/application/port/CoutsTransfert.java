package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Couche anticorruption vers le coût de revient (port publié {@code cout.CoutsPublies}, ADR 0135) : coût par portion des mets. */
public interface CoutsTransfert {

    /** Coût par portion de chaque mets actif au site et au jour ; un mets sans version active est absent. */
    Map<UUID, CoutMetsVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes);
}

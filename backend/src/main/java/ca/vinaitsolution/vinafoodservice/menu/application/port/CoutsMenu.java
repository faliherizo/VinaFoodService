package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutVarianteVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Coûts des mets au site et à la date des prix, vus du menu (couche anticorruption vers le coût de revient, ADR 0121). Aucune
 * portée n'est appliquée : le lecteur exige la permission de lecture des coûts publiée par le coût de revient
 * ({@code CoutsPublies.PERMISSION_LECTURE}) sur le site avant d'exposer un montant.
 */
public interface CoutsMenu {

    /** Au plus 500 mets ; un mets sans version active est absent du résultat. */
    Map<RecetteId, CoutMetsVue> couts(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes);

    /**
     * Coût des mets servis en variante (VF-89), relus sur leur version active et chiffrés comme la fiche (VF-88) ; au plus 500, sinon
     * refus explicite ({@code cout.demande.trop-de-recettes}). Chaque mets demandé est rendu, avec son coût s'il s'applique.
     */
    Map<MetsServi, CoutVarianteVue> variantes(LocataireId locataire, SiteId site, LocalDate jour, Set<MetsServi> servis);
}

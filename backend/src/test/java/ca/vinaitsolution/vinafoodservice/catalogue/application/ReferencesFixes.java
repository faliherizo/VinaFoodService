package ca.vinaitsolution.vinafoodservice.catalogue.application;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.FournisseursCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Catalogues désignés et fournisseurs d'essai : une valeur en vigueur et une retirée par usage, en plus des unités du
 * kilogramme, du litre et de la caisse ; un fournisseur.
 */
final class ReferencesFixes implements ReferencesCatalogue, FournisseursCatalogue {

    static final ReferenceVue VIANDES = valeur("VIANDES", true);
    static final ReferenceVue CATEGORIE_RETIREE = valeur("EPICES", false);
    static final ReferenceVue KG = valeur("KG", true);
    static final ReferenceVue LITRE = valeur("L", true);
    static final ReferenceVue CAISSE = valeur("CAISSE", true);
    static final ReferenceVue UNITE_RETIREE = valeur("GALLON", false);
    static final ReferenceVue LAIT = valeur("LAIT", true);
    static final ReferenceVue OEUFS = valeur("OEUFS", true);
    static final ReferenceVue ALLERGENE_RETIRE = valeur("SULFITES", false);
    static final FournisseurVue DISTRIBUTEUR = new FournisseurVue(UUID.randomUUID(), "DIST", "Distribution Nord");

    private static final Map<Usage, List<ReferenceVue>> VALEURS = Map.of(
            Usage.CATEGORIES, List.of(VIANDES, CATEGORIE_RETIREE),
            Usage.UNITES, List.of(KG, LITRE, CAISSE, UNITE_RETIREE),
            Usage.ALLERGENES, List.of(LAIT, OEUFS, ALLERGENE_RETIRE));

    @Override
    public List<ReferenceVue> valeurs(LocataireId locataire, Usage usage) {
        return VALEURS.get(usage);
    }

    @Override
    public List<FournisseurVue> fournisseurs(LocataireId locataire) {
        return List.of(DISTRIBUTEUR);
    }

    private static ReferenceVue valeur(String code, boolean estEnVigueur) {
        return new ReferenceVue(UUID.randomUUID(), code, Map.of("fr-CA", code), estEnVigueur);
    }
}

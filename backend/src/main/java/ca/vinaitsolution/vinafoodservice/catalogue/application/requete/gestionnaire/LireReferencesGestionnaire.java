package ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.FournisseursCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireReferencesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferencesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Listes de choix du catalogue (ADR 0005) : catégories, unités et allergènes des catalogues que le tenant a désignés, retirées
 * comprises (une denrée peut en citer une), et fournisseurs du tenant ; listes vides sans désignation.
 */
public class LireReferencesGestionnaire {

    private final ReferencesCatalogue references;
    private final FournisseursCatalogue fournisseurs;
    private final PorteeCatalogue portee;

    public LireReferencesGestionnaire(ReferencesCatalogue references, FournisseursCatalogue fournisseurs, PorteeCatalogue portee) {
        this.references = references;
        this.fournisseurs = fournisseurs;
        this.portee = portee;
    }

    /** @throws CatalogueHorsPortee si la permission de lire ne vaut sur aucun site */
    @ReferentielBorne
    public ReferencesVue traiter(LireReferencesRequete requete) {
        if (!portee.estOuverte(PermissionCatalogue.LIRE)) {
            throw new CatalogueHorsPortee();
        }
        LocataireId locataire = requete.locataire();
        return new ReferencesVue(references.valeurs(locataire, ReferencesCatalogue.Usage.CATEGORIES),
                references.valeurs(locataire, ReferencesCatalogue.Usage.UNITES),
                references.valeurs(locataire, ReferencesCatalogue.Usage.ALLERGENES), fournisseurs.fournisseurs(locataire));
    }
}

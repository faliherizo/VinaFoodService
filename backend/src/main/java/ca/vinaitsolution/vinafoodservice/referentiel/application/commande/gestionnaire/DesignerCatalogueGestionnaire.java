package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesignerCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;

/** Le tenant désigne le catalogue d'un rôle, ou retire la désignation (ST-13 bis) ; journalisé comme configuration (MT-05). */
public class DesignerCatalogueGestionnaire {

    static final String CATALOGUE_INCONNU = "referentiel.designation.catalogue-inconnu";

    private final DesignationCatalogueRepository designations;
    private final CatalogueRepository catalogues;

    public DesignerCatalogueGestionnaire(DesignationCatalogueRepository designations, CatalogueRepository catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @ModificationConfiguration(domaine = "referentiel.designation.designer")
    public void traiter(DesignerCatalogueCommande commande) {
        RoleCatalogue role = new RoleCatalogue(commande.role());
        if (commande.catalogue().isEmpty()) {
            designations.retirer(commande.locataire(), role);
            return;
        }
        CatalogueId catalogue = new CatalogueId(commande.catalogue().get());
        if (catalogues.charger(commande.locataire(), catalogue).isEmpty()) {
            throw ValidationEchouee.surLeChamp("catalogueId", CATALOGUE_INCONNU);
        }
        designations.enregistrer(new DesignationCatalogue(commande.locataire(), role, catalogue));
    }
}

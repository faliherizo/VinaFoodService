package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.DesignerCatalogueTypesCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;

/** Le tenant désigne lequel de ses catalogues fournit les types d'installation (MT-04, CA-7) : aucun nom n'est figé. */
public class DesignerCatalogueTypesGestionnaire {

    static final String CATALOGUE_INCONNU = "organisation.parametres.catalogue-inconnu";

    private final ParametresOrganisationRepository parametres;
    private final CataloguesReferentiel catalogues;

    public DesignerCatalogueTypesGestionnaire(ParametresOrganisationRepository parametres,
                                              CataloguesReferentiel catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @ModificationConfiguration(domaine = "organisation.parametres.designer")
    public void traiter(DesignerCatalogueTypesCommande commande) {
        boolean estInconnu = commande.catalogue()
                .filter(id -> catalogues.catalogue(commande.locataire(), new CatalogueTypesId(id)).isEmpty()).isPresent();
        if (estInconnu) {
            throw ValidationEchouee.surLeChamp("catalogueTypesInstallationId", CATALOGUE_INCONNU);
        }
        ParametresOrganisation courants = parametres.charger(commande.locataire());
        courants.designerCatalogueTypes(commande.catalogue().map(CatalogueTypesId::new));
        parametres.enregistrer(courants);
    }
}

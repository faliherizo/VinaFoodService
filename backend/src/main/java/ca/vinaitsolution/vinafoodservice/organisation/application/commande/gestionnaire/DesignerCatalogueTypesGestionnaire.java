package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.DesignerCatalogueTypesCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.Optional;
import java.util.UUID;

/**
 * Le tenant désigne lesquels de ses catalogues fournissent les types de site et les types de lieu de stockage (VF-01a, CA-4) :
 * aucun nom n'est figé. La désignation remplace les deux usages à la fois.
 */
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
        ErreursValidation erreurs = new ErreursValidation();
        verifier(commande.locataire(), commande.typesSite(), "catalogueTypesInstallationId", erreurs);
        verifier(commande.locataire(), commande.typesLieux(), "catalogueTypesLieuxId", erreurs);
        erreurs.verifier();
        ParametresOrganisation courants = parametres.charger(commande.locataire());
        courants.designer(UsageCatalogue.TYPES_SITE, commande.typesSite().map(CatalogueTypesId::new));
        courants.designer(UsageCatalogue.TYPES_LIEU, commande.typesLieux().map(CatalogueTypesId::new));
        parametres.enregistrer(courants);
    }

    private void verifier(LocataireId locataire, Optional<UUID> catalogue, String champ, ErreursValidation erreurs) {
        catalogue.filter(id -> catalogues.catalogue(locataire, new CatalogueTypesId(id)).isEmpty())
                .ifPresent(id -> erreurs.ajouter(champ, CATALOGUE_INCONNU));
    }
}

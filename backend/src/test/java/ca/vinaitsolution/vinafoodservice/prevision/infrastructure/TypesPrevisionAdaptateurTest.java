package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.TypesPrevisionContrat;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/** Contrat des types de la prévision contre les ports publiés du module referentiel, sur PostgreSQL réel (RLS forcée). */
class TypesPrevisionAdaptateurTest extends IntegrationPostgres implements TypesPrevisionContrat {

    @Autowired
    private TypesPrevision types;

    @Autowired
    private CatalogueRepository catalogues;

    @Autowired
    private ValeurCatalogueRepository valeurs;

    @Autowired
    private DesignationCatalogueRepository designations;

    @Override
    public TypesPrevision types() {
        return types;
    }

    @Override
    public void designer(LocataireId locataire, String role, List<Valeur> valeursDuCatalogue) {
        Catalogue catalogue = CatalogueFabrique.catalogue(locataire, "types-" + role.replace('.', '-'));
        catalogues.ajouter(catalogue);
        for (Valeur valeur : valeursDuCatalogue) {
            ValeurCatalogue enregistree = CatalogueFabrique.valeur(catalogue, valeur.code());
            if (!valeur.estEnVigueur()) {
                enregistree.retirer(CatalogueFabrique.DEBUT.plusDays(1));
            }
            valeurs.ajouter(enregistree);
        }
        designations.enregistrer(new DesignationCatalogue(locataire, new RoleCatalogue(role), catalogue.id()));
    }
}

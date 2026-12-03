package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.SystemeSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié aux autres modules ; la vigueur s'évalue au jour de l'horloge de la plateforme. */
@Component
public class ValeursCatalogueAdaptateur implements ValeursCatalogue {

    private final CatalogueLecture lecture;
    private final Horloge horloge;

    public ValeursCatalogueAdaptateur(CatalogueLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    @Override
    @ReferentielBorne
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return lecture.catalogues(locataire);
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return lecture.catalogue(locataire, new CatalogueId(UUID.fromString(catalogueId)));
    }

    @Override
    @ReferentielBorne
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        return lecture.valeursBornees(locataire, new CatalogueId(UUID.fromString(catalogueId)), horloge.aujourdhui());
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource,
                                                 String codeSource) {
        Optional<CatalogueVue> catalogue = catalogue(locataire, catalogueId);
        if (catalogue.isEmpty()) {
            return Optional.empty();
        }
        try {
            Correspondance.Origine origine = new Correspondance.Origine(new SystemeSource(systemeSource),
                    new CodeSource(codeSource));
            return lecture.resoudre(locataire, new CodeCatalogue(catalogue.get().code()), origine, horloge.aujourdhui());
        } catch (ValidationEchouee codeHorsFormat) {
            // Un code reçu hors du format des correspondances ne peut correspondre à rien : « sans correspondance ».
            return Optional.empty();
        }
    }
}

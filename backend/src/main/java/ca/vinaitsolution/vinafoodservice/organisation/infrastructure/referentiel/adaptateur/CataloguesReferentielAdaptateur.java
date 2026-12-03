package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeInstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers le port publié du module referentiel : aucun type de ce module ne traverse la frontière. */
@Component
public class CataloguesReferentielAdaptateur implements CataloguesReferentiel {

    private final ValeursCatalogue referentiel;

    public CataloguesReferentielAdaptateur(ValeursCatalogue referentiel) {
        this.referentiel = referentiel;
    }

    @Override
    @ReferentielBorne
    public List<CatalogueDisponibleVue> catalogues(LocataireId locataire) {
        return referentiel.catalogues(locataire).stream()
                .map(catalogue -> new CatalogueDisponibleVue(catalogue.id(), catalogue.code(), catalogue.libelles()))
                .toList();
    }

    @Override
    public Optional<CatalogueDisponibleVue> catalogue(LocataireId locataire, CatalogueTypesId catalogue) {
        return referentiel.catalogue(locataire, catalogue.valeur().toString())
                .map(trouve -> new CatalogueDisponibleVue(trouve.id(), trouve.code(), trouve.libelles()));
    }

    @Override
    @ReferentielBorne
    public List<TypeInstallationVue> valeurs(LocataireId locataire, CatalogueTypesId catalogue) {
        return referentiel.valeurs(locataire, catalogue.valeur().toString()).stream()
                .map(valeur -> new TypeInstallationVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur()))
                .toList();
    }
}

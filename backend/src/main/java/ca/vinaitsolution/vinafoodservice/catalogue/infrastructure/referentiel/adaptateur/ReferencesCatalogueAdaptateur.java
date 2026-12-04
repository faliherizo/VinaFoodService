package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers les ports publiés du module referentiel : pour chaque usage, le catalogue est celui que le tenant a
 * désigné pour le rôle de l'usage ; aucun nom de catalogue n'est connu du logiciel (ADR 0005).
 */
@Component
public class ReferencesCatalogueAdaptateur implements ReferencesCatalogue {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public ReferencesCatalogueAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public List<ReferenceVue> valeurs(LocataireId locataire, Usage usage) {
        return designations.designe(locataire, usage.role())
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .map(valeur -> new ReferenceVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur()))
                        .toList())
                .orElse(List.of());
    }
}

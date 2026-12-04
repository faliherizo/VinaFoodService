package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Couche anticorruption vers les ports publiés du module referentiel : chaque type vient du catalogue que le tenant a désigné
 * pour le rôle demandé ; aucun nom de catalogue n'est connu du logiciel (ADR 0005).
 */
@Component
public class TypesPrevisionAdaptateur implements TypesPrevision {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public TypesPrevisionAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public Optional<List<TypePrevisionVue>> types(LocataireId locataire, String role) {
        return designations.designe(locataire, role).map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                .map(valeur -> new TypePrevisionVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList());
    }
}

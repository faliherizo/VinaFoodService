package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers les ports publiés du module referentiel : chaque liste vient du catalogue que le tenant a désigné pour
 * le rôle ; aucun nom de catalogue n'est connu du logiciel (ADR 0005).
 */
@Component
public class ReferencesInventaireAdaptateur implements ReferencesInventaire {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public ReferencesInventaireAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public List<ReferenceInventaireVue> valeurs(LocataireId locataire, RoleReference role) {
        return designations.designe(locataire, role.code()).map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                .map(valeur -> new ReferenceInventaireVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList())
                .orElse(List.of());
    }
}

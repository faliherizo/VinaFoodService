package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le référentiel : les motifs de retour viennent du catalogue que le tenant désigne (ADR 0005). */
@Component
public class ReferencesApprovisionnementAdaptateur implements ReferencesApprovisionnement {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public ReferencesApprovisionnementAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public List<MotifRetourVue> motifsRetour(LocataireId locataire) {
        return designations.designe(locataire, MOTIFS_RETOUR).map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                .map(valeur -> new MotifRetourVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList())
                .orElse(List.of());
    }
}

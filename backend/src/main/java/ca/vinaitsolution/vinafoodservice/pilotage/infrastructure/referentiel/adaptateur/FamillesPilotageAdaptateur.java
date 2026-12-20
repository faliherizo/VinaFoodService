package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FamillesPilotage;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Libellés des catégories de denrées du catalogue que le tenant a désigné (rôle publié par le catalogue), dans la langue demandée,
 * sinon la langue de référence, sinon le code (VF-51).
 */
@Component
public class FamillesPilotageAdaptateur implements FamillesPilotage {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public FamillesPilotageAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> libelles(LocataireId locataire, String langue) {
        return designations.designe(locataire, ReferencesCatalogue.Usage.CATEGORIES.role())
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .collect(Collectors.toMap(ValeurCatalogueVue::id, valeur -> TypesRepasPilotageAdaptateur.libelle(valeur, langue))))
                .orElse(Map.of());
    }
}

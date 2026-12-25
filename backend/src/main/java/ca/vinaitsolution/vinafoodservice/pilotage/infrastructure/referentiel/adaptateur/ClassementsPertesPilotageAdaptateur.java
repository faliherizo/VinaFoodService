package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Libellés des causes et des catégories de pertes (VF-98) : valeurs, retirées comprises, des catalogues que le tenant a désignés pour
 * les rôles publiés par la production, dans la langue demandée, sinon la langue de référence, sinon le code.
 */
@Component
public class ClassementsPertesPilotageAdaptateur implements ClassementsPertesPilotage {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public ClassementsPertesPilotageAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> causes(LocataireId locataire, String langue) {
        return libelles(locataire, ProductionPubliee.ROLE_CAUSES_PERTE, langue);
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> categories(LocataireId locataire, String langue) {
        return libelles(locataire, ProductionPubliee.ROLE_CATEGORIES_PERTE, langue);
    }

    private Map<UUID, String> libelles(LocataireId locataire, String role, String langue) {
        return designations.designe(locataire, role)
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .collect(Collectors.toMap(ValeurCatalogueVue::id, valeur -> TypesRepasPilotageAdaptateur.libelle(valeur, langue))))
                .orElse(Map.of());
    }
}

package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Libellés des types de repas du catalogue que le tenant a désigné pour la production (rôle publié par la production) ; valeurs hors
 * vigueur comprises, puisqu'un rapport porte sur le passé.
 */
@Component
public class TypesRepasPilotageAdaptateur implements TypesRepasPilotage {

    static final String LANGUE_DE_REFERENCE = "fr-CA";

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public TypesRepasPilotageAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> libelles(LocataireId locataire, String langue) {
        return designations.designe(locataire, ProductionPubliee.ROLE_TYPES_REPAS)
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .collect(Collectors.toMap(ValeurCatalogueVue::id, valeur -> libelle(valeur, langue))))
                .orElse(Map.of());
    }

    static String libelle(ValeurCatalogueVue valeur, String langue) {
        return Optional.ofNullable(valeur.libelles().get(langue)).or(() -> Optional.ofNullable(valeur.libelles().get(LANGUE_DE_REFERENCE)))
                .orElse(valeur.code());
    }
}

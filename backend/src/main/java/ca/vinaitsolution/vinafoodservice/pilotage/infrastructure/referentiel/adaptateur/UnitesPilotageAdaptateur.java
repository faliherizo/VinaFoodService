package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.UnitesPilotage;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Codes des unités du catalogue désigné « catalogue.unites » par le tenant ; aucun si le catalogue n'est pas désigné. */
@Component
public class UnitesPilotageAdaptateur implements UnitesPilotage {

    static final String ROLE_UNITES = "catalogue.unites";

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public UnitesPilotageAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> codes(LocataireId locataire) {
        return designations.designe(locataire, ROLE_UNITES)
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .collect(Collectors.toMap(ValeurCatalogueVue::id, ValeurCatalogueVue::code)))
                .orElse(Map.of());
    }
}

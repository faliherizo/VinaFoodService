package ca.vinaitsolution.vinafoodservice.menu.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers les ports publiés du module referentiel : le catalogue est celui que le tenant a désigné pour le
 * rôle {@value JourneesThematiques#ROLE} ; aucun nom de catalogue n'est connu du logiciel (ADR 0005).
 */
@Component
public class JourneesThematiquesAdaptateur implements JourneesThematiques {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;

    public JourneesThematiquesAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        this.designations = designations;
        this.valeurs = valeurs;
    }

    @Override
    @ReferentielBorne
    public List<JourneeThematiqueVue> journees(LocataireId locataire) {
        return designations.designe(locataire, ROLE)
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .map(valeur -> new JourneeThematiqueVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur()))
                        .toList())
                .orElse(List.of());
    }
}

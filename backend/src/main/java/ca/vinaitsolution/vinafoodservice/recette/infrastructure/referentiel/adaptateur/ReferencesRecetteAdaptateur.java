package ca.vinaitsolution.vinafoodservice.recette.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Couche anticorruption : types de plat, modes de cuisson et ustensiles dans les catalogues que le tenant a désignés pour les rôles
 * du bottin (module referentiel) ; unités, allergènes et catégories (EF-02) tels que le catalogue des denrées les publie (mêmes valeurs que ses
 * conversions et ses allergènes). Aucun nom de catalogue n'est connu du logiciel (ADR 0005).
 */
@Component
public class ReferencesRecetteAdaptateur implements ReferencesRecette {

    private static final Map<Usage, String> ROLES = Map.of(Usage.TYPES_PLAT, "recette.types-plat",
            Usage.MODES_CUISSON, "recette.modes-cuisson", Usage.USTENSILES, "recette.ustensiles");

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;
    private final ReferencesCatalogue catalogue;

    /** Ports publiés du module referentiel. */
    public record Referentiel(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
    }

    public ReferencesRecetteAdaptateur(Referentiel referentiel, ReferencesCatalogue catalogue) {
        this.designations = referentiel.designations();
        this.valeurs = referentiel.valeurs();
        this.catalogue = catalogue;
    }

    @Override
    @ReferentielBorne
    public List<ReferenceRecetteVue> valeurs(LocataireId locataire, Usage usage) {
        return switch (usage) {
            case UNITES -> catalogue(locataire, ReferencesCatalogue.Usage.UNITES);
            case ALLERGENES -> catalogue(locataire, ReferencesCatalogue.Usage.ALLERGENES);
            case CATEGORIES -> catalogue(locataire, ReferencesCatalogue.Usage.CATEGORIES);
            default -> designees(locataire, ROLES.get(usage));
        };
    }

    private List<ReferenceRecetteVue> catalogue(LocataireId locataire, ReferencesCatalogue.Usage usage) {
        return catalogue.valeurs(locataire, usage).stream()
                .map(valeur -> new ReferenceRecetteVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList();
    }

    private List<ReferenceRecetteVue> designees(LocataireId locataire, String role) {
        return designations.designe(locataire, role)
                .map(designe -> valeurs.valeurs(locataire, designe.toString()).stream()
                        .map(valeur -> new ReferenceRecetteVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur()))
                        .toList())
                .orElse(List.of());
    }
}

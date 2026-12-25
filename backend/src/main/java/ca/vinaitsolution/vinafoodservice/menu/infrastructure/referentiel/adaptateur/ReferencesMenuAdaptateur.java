package ca.vinaitsolution.vinafoodservice.menu.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers les ports publiés : types de repas et familles d'aliments des catalogues que le tenant a désignés pour
 * les rôles du menu ({@value ReferencesMenu#ROLE_TYPES_REPAS}, {@value ReferencesMenu#ROLE_FAMILLES}) ; types de plat du bottin, tels
 * que le module recette les publie ; types de site, tels que le module organisation les publie (VF-90). Aucun nom de catalogue n'est
 * connu du logiciel (ADR 0005).
 */
@Component
public class ReferencesMenuAdaptateur implements ReferencesMenu {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;
    private final ReferencesRecette recette;
    private final TypesStructure structure;

    public ReferencesMenuAdaptateur(DesignationsCatalogues designations, ValeursCatalogue valeurs, ReferencesRecette recette,
                                    TypesStructure structure) {
        this.designations = designations;
        this.valeurs = valeurs;
        this.recette = recette;
        this.structure = structure;
    }

    @Override
    @ReferentielBorne
    public List<ReferenceMenuVue> valeurs(LocataireId locataire, Usage usage) {
        return switch (usage) {
            case TYPES_REPAS -> designees(locataire, ROLE_TYPES_REPAS);
            case FAMILLES -> designees(locataire, ROLE_FAMILLES);
            case TYPES_PLAT -> recette.valeurs(locataire, ReferencesRecette.Usage.TYPES_PLAT).stream()
                    .map(valeur -> new ReferenceMenuVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList();
            case TYPES_SITE -> structure.types(locataire, UsageCatalogue.TYPES_SITE).stream()
                    .map(type -> new ReferenceMenuVue(type.id(), type.code(), type.libelles(), type.estEnVigueur())).toList();
        };
    }

    private List<ReferenceMenuVue> designees(LocataireId locataire, String role) {
        return designations.designe(locataire, role)
                .map(catalogue -> valeurs.valeurs(locataire, catalogue.toString()).stream()
                        .map(valeur -> new ReferenceMenuVue(valeur.id(), valeur.code(), valeur.libelles(), valeur.estEnVigueur()))
                        .toList())
                .orElse(List.of());
    }
}

package ca.vinaitsolution.vinafoodservice.recette.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.DesignerUniteMasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireNutritionVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireParametresNutritionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.service.NormesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.application.service.SourcesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetageSanteCanada;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Valeur nutritive de la recette (VF-05b, ADR 0118) : l'arrondi de l'étiquette est une stratégie choisie ici (ADR 0104). */
@Configuration
public class ConfigurationNutritionRecette {

    /** Arrondis du tableau canadien : même norme que les valeurs quotidiennes du catalogue (vérifié par NormeRecetteAdaptateurTest). */
    @Bean
    PolitiqueArrondiEtiquetage politiqueArrondiEtiquetage() {
        return new PolitiqueArrondiEtiquetageSanteCanada();
    }

    @Bean
    LireParametresNutritionGestionnaire lireParametresNutritionGestionnaire(ParametresNutritionRepository parametres, PorteeRecette portee) {
        return new LireParametresNutritionGestionnaire(parametres, portee);
    }

    @Bean
    DesignerUniteMasseGestionnaire designerUniteMasseGestionnaire(ParametresNutritionRepository parametres, ReferencesRecette references,
                                                                  PorteeRecette portee, Horloge horloge) {
        return new DesignerUniteMasseGestionnaire(parametres, references, portee, horloge);
    }

    @Bean
    SourcesNutrition sourcesNutrition(RecetteLecture lecture, ParametresNutritionRepository parametres,
                                                             DenreesRecette denrees) {
        return new SourcesNutrition(lecture, parametres, denrees);
    }

    @Bean
    LireNutritionVersionGestionnaire lireNutritionVersionGestionnaire(SourcesNutrition sources, NormeRecette norme,
                                                                      PolitiqueArrondiEtiquetage arrondi, PorteeRecette portee) {
        return new LireNutritionVersionGestionnaire(sources, new NormesNutrition(norme, arrondi), portee);
    }
}

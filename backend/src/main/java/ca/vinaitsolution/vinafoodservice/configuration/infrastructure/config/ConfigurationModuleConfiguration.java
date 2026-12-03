package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.PermissionsCourantes;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.FabriqueChampsGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.PublierFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RedigerFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.ListerFormulairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirComplementAideGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RetirerComplementAideGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireComplementAideGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.ListerComplementsAideGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationModuleConfiguration {

    @Bean
    DefinirTableauDeBordGestionnaire definirTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        return new DefinirTableauDeBordGestionnaire(tableaux);
    }

    @Bean
    LireSessionGestionnaire lireSessionGestionnaire(TableauDeBordRepository tableaux, PermissionsCourantes courantes) {
        return new LireSessionGestionnaire(tableaux, courantes);
    }

    @Bean
    LireTableauDeBordGestionnaire lireTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        return new LireTableauDeBordGestionnaire(tableaux);
    }

    @Bean
    FabriqueChampsGestionnaire fabriqueChampsGestionnaire(ValeursCatalogue catalogues) {
        return new FabriqueChampsGestionnaire(catalogues);
    }

    @Bean
    CreerFormulaireGestionnaire creerFormulaireGestionnaire(FormulaireRepository formulaires, FabriqueChampsGestionnaire fabrique,
                                                            GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerFormulaireGestionnaire(formulaires, fabrique, new CreerFormulaireGestionnaire.Services(generateur, horloge));
    }

    @Bean
    RedigerFormulaireGestionnaire redigerFormulaireGestionnaire(FormulaireRepository formulaires, FabriqueChampsGestionnaire fabrique,
                                                                Horloge horloge) {
        return new RedigerFormulaireGestionnaire(formulaires, fabrique, horloge);
    }

    @Bean
    PublierFormulaireGestionnaire publierFormulaireGestionnaire(FormulaireRepository formulaires, Horloge horloge) {
        return new PublierFormulaireGestionnaire(formulaires, horloge);
    }

    @Bean
    ListerFormulairesGestionnaire listerFormulairesGestionnaire(FormulaireRepository formulaires) {
        return new ListerFormulairesGestionnaire(formulaires);
    }

    @Bean
    DefinirComplementAideGestionnaire definirComplementAideGestionnaire(ComplementAideRepository complements) {
        return new DefinirComplementAideGestionnaire(complements);
    }

    @Bean
    RetirerComplementAideGestionnaire retirerComplementAideGestionnaire(ComplementAideRepository complements) {
        return new RetirerComplementAideGestionnaire(complements);
    }

    @Bean
    LireComplementAideGestionnaire lireComplementAideGestionnaire(ComplementAideRepository complements) {
        return new LireComplementAideGestionnaire(complements);
    }

    @Bean
    ListerComplementsAideGestionnaire listerComplementsAideGestionnaire(ComplementAideRepository complements) {
        return new ListerComplementsAideGestionnaire(complements);
    }
}

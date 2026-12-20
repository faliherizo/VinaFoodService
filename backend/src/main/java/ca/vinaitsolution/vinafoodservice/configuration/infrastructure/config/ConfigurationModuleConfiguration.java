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
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.ModifierProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RetirerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.AdmissionProfils;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.CompositionDuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationModuleConfiguration {

    @Bean
    DefinirTableauDeBordGestionnaire definirTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        return new DefinirTableauDeBordGestionnaire(tableaux);
    }

    @Bean
    CompositionDuProfil compositionDuProfil(ProfilsCompositionRepository profils, TableauDeBordRepository tableaux, RolesAttribues roles) {
        return new CompositionDuProfil(profils, tableaux, roles);
    }

    @Bean
    LireSessionGestionnaire lireSessionGestionnaire(CompositionDuProfil compositions, PermissionsCourantes courantes) {
        return new LireSessionGestionnaire(compositions, courantes);
    }

    @Bean
    LireTableauDeBordGestionnaire lireTableauDeBordGestionnaire(TableauDeBordRepository tableaux, ProfilsCompositionRepository profils,
                                                                RolesAttribues roles) {
        return new LireTableauDeBordGestionnaire(tableaux, profils, roles);
    }

    @Bean
    CreerProfilCompositionGestionnaire creerProfilCompositionGestionnaire(ProfilsCompositionRepository profils, RolesAttribues roles,
                                                                          GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerProfilCompositionGestionnaire(profils, new AdmissionProfils(roles),
                new CreerProfilCompositionGestionnaire.Services(generateur, horloge));
    }

    @Bean
    ModifierProfilCompositionGestionnaire modifierProfilCompositionGestionnaire(ProfilsCompositionRepository profils, RolesAttribues roles,
                                                                                Horloge horloge) {
        return new ModifierProfilCompositionGestionnaire(profils, new AdmissionProfils(roles), horloge);
    }

    @Bean
    RetirerProfilCompositionGestionnaire retirerProfilCompositionGestionnaire(ProfilsCompositionRepository profils) {
        return new RetirerProfilCompositionGestionnaire(profils);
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

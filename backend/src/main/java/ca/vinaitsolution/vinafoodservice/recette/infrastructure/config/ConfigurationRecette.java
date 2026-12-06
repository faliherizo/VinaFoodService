package ca.vinaitsolution.vinafoodservice.recette.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.CreerRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierFicheRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.OuvrirVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireReferencesRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.FicheValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.integration.adaptateur.RepriseRecettesAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur.RecetteRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.RecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.VersionRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.referentiel.adaptateur.ReferencesRecetteAdaptateur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationRecette {

    @Bean
    RecetteRepositoryAdaptateur.Depots depotsRecette(RecetteDepot recettes, VersionRecetteDepot versions) {
        return new RecetteRepositoryAdaptateur.Depots(recettes, versions);
    }

    @Bean
    ReferencesRecetteAdaptateur.Referentiel referentielRecette(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        return new ReferencesRecetteAdaptateur.Referentiel(designations, valeurs);
    }

    @Bean
    EditionRecetteGestionnaire.Services servicesEditionRecette(RecetteRepository recettes, PorteeRecette portee, Horloge horloge) {
        return new EditionRecetteGestionnaire.Services(recettes, portee, horloge);
    }

    @Bean
    ContenuValidation contenuValidation(ReferencesRecette references, DenreesRecette denrees) {
        return new ContenuValidation(references, denrees);
    }

    @Bean
    FicheValidation ficheValidation(ReferencesRecette references) {
        return new FicheValidation(references);
    }

    @Bean
    CreerRecetteGestionnaire creerRecetteGestionnaire(EditionRecetteGestionnaire.Services services, FicheValidation fiches,
                                                      GenerateurIdentifiant generateur) {
        return new CreerRecetteGestionnaire(services, fiches, generateur);
    }

    @Bean
    ModifierFicheRecetteGestionnaire modifierFicheRecetteGestionnaire(EditionRecetteGestionnaire.Services services,
                                                                      FicheValidation fiches) {
        return new ModifierFicheRecetteGestionnaire(services, fiches);
    }

    @Bean
    ModifierBrouillonGestionnaire modifierBrouillonGestionnaire(EditionRecetteGestionnaire.Services services, ContenuValidation validation) {
        return new ModifierBrouillonGestionnaire(services, validation);
    }

    @Bean
    OuvrirVersionGestionnaire ouvrirVersionGestionnaire(EditionRecetteGestionnaire.Services services) {
        return new OuvrirVersionGestionnaire(services);
    }

    @Bean
    ActiverBrouillonGestionnaire activerBrouillonGestionnaire(EditionRecetteGestionnaire.Services services, DenreesRecette denrees) {
        return new ActiverBrouillonGestionnaire(services, denrees);
    }

    @Bean
    ListerRecettesGestionnaire listerRecettesGestionnaire(RecetteLecture lecture, DenreesRecette denrees, PorteeRecette portee) {
        return new ListerRecettesGestionnaire(lecture, denrees, portee);
    }

    @Bean
    LireRecetteGestionnaire lireRecetteGestionnaire(RecetteLecture lecture, PorteeRecette portee) {
        return new LireRecetteGestionnaire(lecture, portee);
    }

    @Bean
    LireVersionGestionnaire lireVersionGestionnaire(RecetteLecture lecture, DenreesRecette denrees, PorteeRecette portee) {
        return new LireVersionGestionnaire(lecture, denrees, portee);
    }

    @Bean
    LireReferencesRecetteGestionnaire lireReferencesRecetteGestionnaire(ReferencesRecette references, PorteeRecette portee) {
        return new LireReferencesRecetteGestionnaire(references, portee);
    }

    @Bean
    RechercherDenreesGestionnaire rechercherDenreesGestionnaire(DenreesRecette denrees, PorteeRecette portee) {
        return new RechercherDenreesGestionnaire(denrees, portee);
    }

    @Bean
    RepriseRecettesAdaptateur.Sources sourcesRepriseRecettes(ReferencesRecette references, RepertoireDenrees denrees,
                                                            RecetteLecture recettes) {
        return new RepriseRecettesAdaptateur.Sources(references, denrees, recettes);
    }

    @Bean
    RepriseRecettesAdaptateur.Commandes commandesRepriseRecettes(CreerRecetteGestionnaire creer,
                                                                ModifierBrouillonGestionnaire modifier,
                                                                ActiverBrouillonGestionnaire activer) {
        return new RepriseRecettesAdaptateur.Commandes(creer, modifier, activer);
    }

    @Bean
    CibleReprise repriseRecettes(RepriseRecettesAdaptateur.Sources sources, RepriseRecettesAdaptateur.Commandes commandes) {
        return new RepriseRecettesAdaptateur(sources, commandes);
    }
}

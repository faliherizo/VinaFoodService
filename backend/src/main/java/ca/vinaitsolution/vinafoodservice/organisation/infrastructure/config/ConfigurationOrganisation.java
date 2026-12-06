package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.AffecterPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerRegionGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.DesignerCatalogueTypesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.ModifierInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.OuvrirLieuStockageGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.TerminerAffectationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireParametresOrganisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerAffectationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerInstallationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerLieuxStockageGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerPartenairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerRegionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerTypesStructureGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.proprietes.ProprietesOrganisation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationOrganisation {

    @Bean
    CreerRegionGestionnaire creerRegionGestionnaire(RegionRepository regions, GenerateurIdentifiant generateur) {
        return new CreerRegionGestionnaire(regions, generateur);
    }

    @Bean
    CreerPartenaireGestionnaire creerPartenaireGestionnaire(PartenaireRepository partenaires, GenerateurIdentifiant generateur) {
        return new CreerPartenaireGestionnaire(partenaires, generateur);
    }

    @Bean
    AffecterPartenaireGestionnaire.Depots depotsAffectation(PartenaireRepository partenaires, InstallationRepository installations,
                                                            AffectationRepository affectations) {
        return new AffecterPartenaireGestionnaire.Depots(partenaires, installations, affectations);
    }

    @Bean
    AffecterPartenaireGestionnaire affecterPartenaireGestionnaire(AffecterPartenaireGestionnaire.Depots depots,
                                                                  GenerateurIdentifiant generateur, PorteeUtilisateur portee) {
        return new AffecterPartenaireGestionnaire(depots, generateur, portee);
    }

    @Bean
    TerminerAffectationGestionnaire terminerAffectationGestionnaire(AffectationRepository affectations, PorteeUtilisateur portee) {
        return new TerminerAffectationGestionnaire(affectations, portee);
    }

    @Bean
    ListerPartenairesGestionnaire listerPartenairesGestionnaire(PartenaireLecture lecture, PorteeUtilisateur portee) {
        return new ListerPartenairesGestionnaire(lecture, portee);
    }

    @Bean
    ListerAffectationsGestionnaire listerAffectationsGestionnaire(PartenaireLecture lecture, Horloge horloge,
                                                                  PorteeUtilisateur portee) {
        return new ListerAffectationsGestionnaire(lecture, horloge, portee);
    }

    @Bean
    ListerRegionsGestionnaire listerRegionsGestionnaire(InstallationLecture lecture) {
        return new ListerRegionsGestionnaire(lecture);
    }

    @Bean
    CreerInstallationGestionnaire.Depots depotsInstallation(InstallationRepository installations, RegionRepository regions) {
        return new CreerInstallationGestionnaire.Depots(installations, regions);
    }

    @Bean
    CreerInstallationGestionnaire.Services servicesInstallation(GenerateurIdentifiant generateur, Horloge horloge,
                                                                ProprietesOrganisation proprietes) {
        return new CreerInstallationGestionnaire.Services(generateur, horloge, proprietes.fuseau());
    }

    @Bean
    CreerInstallationGestionnaire creerInstallationGestionnaire(CreerInstallationGestionnaire.Depots depots,
                                                                CreerInstallationGestionnaire.Services services,
                                                                TypesStructure types) {
        return new CreerInstallationGestionnaire(depots, services, types);
    }

    @Bean
    ListerTypesStructureGestionnaire listerTypesStructureGestionnaire(TypesStructure types) {
        return new ListerTypesStructureGestionnaire(types);
    }

    @Bean
    LireParametresOrganisationGestionnaire lireParametresOrganisationGestionnaire(
            ParametresOrganisationRepository parametres, CataloguesReferentiel catalogues) {
        return new LireParametresOrganisationGestionnaire(parametres, catalogues);
    }

    @Bean
    DesignerCatalogueTypesGestionnaire designerCatalogueTypesGestionnaire(ParametresOrganisationRepository parametres,
                                                                          CataloguesReferentiel catalogues) {
        return new DesignerCatalogueTypesGestionnaire(parametres, catalogues);
    }

    @Bean
    FermerInstallationGestionnaire fermerInstallationGestionnaire(InstallationRepository installations,
                                                                  AffectationRepository affectations, Horloge horloge,
                                                                  PorteeUtilisateur portee) {
        return new FermerInstallationGestionnaire(installations, affectations, horloge, portee);
    }

    @Bean
    ModifierInstallationGestionnaire modifierInstallationGestionnaire(InstallationRepository installations,
                                                                      RegionRepository regions, Horloge horloge,
                                                                      PorteeUtilisateur portee) {
        return new ModifierInstallationGestionnaire(installations, regions, horloge, portee);
    }

    @Bean
    LireInstallationGestionnaire lireInstallationGestionnaire(InstallationLecture installations, Horloge horloge,
                                                              PorteeUtilisateur portee) {
        return new LireInstallationGestionnaire(installations, horloge, portee);
    }

    @Bean
    OuvrirLieuStockageGestionnaire.Depots depotsLieuStockage(InstallationRepository installations, LieuStockageRepository lieux) {
        return new OuvrirLieuStockageGestionnaire.Depots(installations, lieux);
    }

    @Bean
    OuvrirLieuStockageGestionnaire ouvrirLieuStockageGestionnaire(OuvrirLieuStockageGestionnaire.Depots depots,
                                                                  GenerateurIdentifiant generateur, PorteeUtilisateur portee,
                                                                  TypesStructure types) {
        return new OuvrirLieuStockageGestionnaire(depots, generateur, portee, types);
    }

    @Bean
    ListerInstallationsGestionnaire listerInstallationsGestionnaire(InstallationLecture installations, Horloge horloge,
                                                                    PorteeUtilisateur portee) {
        return new ListerInstallationsGestionnaire(installations, horloge, portee);
    }

    @Bean
    ListerLieuxStockageGestionnaire listerLieuxStockageGestionnaire(InstallationLecture installations, Horloge horloge,
                                                                    PorteeUtilisateur portee) {
        return new ListerLieuxStockageGestionnaire(installations, horloge, portee);
    }
}

package ca.vinaitsolution.vinafoodservice.production.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.CorrigerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.RemplacerParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.DenreesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.SitesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.JourneeProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.LireParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerPertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ReferencesProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.service.EnvironnementProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EvaluationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.PublicationPerte;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur.LecturesProductionAdaptateur;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ParametresProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.PerteDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.SurplusDepot;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur.RegistresProductionHorsLigneAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du module production (VF-13) : gestionnaires et collaborateurs, sans état. */
@Configuration
public class ConfigurationProduction {

    @Bean
    VerificationsProduction verificationsProduction(SitesProduction sites, ReferencesProduction references, PorteeUtilisateur portee) {
        return new VerificationsProduction(sites, references, portee);
    }

    @Bean
    SiteLisible siteLisibleProduction(PorteeUtilisateur portee, SitesProduction sites) {
        return new SiteLisible(portee, sites);
    }

    @Bean
    EnvironnementProduction environnementProduction(Horloge horloge, GenerateurIdentifiant generateur,
                                                    PublicateurEvenements publicateur) {
        return new EnvironnementProduction(horloge, generateur, publicateur);
    }

    @Bean
    EvaluationPerte evaluationPerte(ProductionRepository productions, CoutsProduction couts) {
        return new EvaluationPerte(productions, couts);
    }

    @Bean
    PublicationPerte publicationPerte(PublicateurEvenements publicateur) {
        return new PublicationPerte(publicateur);
    }

    @Bean
    EnregistrerProductionGestionnaire enregistrerProductionGestionnaire(ProductionRepository productions,
                                                                        ParametresProductionRepository parametres,
                                                                        VerificationsProduction verifications,
                                                                        SourcesProduction sources) {
        return new EnregistrerProductionGestionnaire(new EnregistrerProductionGestionnaire.Depots(productions, parametres), verifications,
                sources.mets(), sources.environnement());
    }

    /** Port publié à la synchronisation de la tablette (VF-40, ADR 0168) : journée du site et saisies rejouées. */
    @Bean
    RegistresProductionHorsLigne registresProductionHorsLigne(JourneeLecture journee, ReferencesProduction references,
                                                              ParametresProductionLecture parametres,
                                                              RegistresProductionHorsLigneAdaptateur.Commandes commandes) {
        return new RegistresProductionHorsLigneAdaptateur(new RegistresProductionHorsLigneAdaptateur.Lectures(journee, references,
                parametres), commandes);
    }

    @Bean
    RegistresProductionHorsLigneAdaptateur.Commandes commandesProductionHorsLigne(EnregistrerProductionGestionnaire productions,
                                                                                 EnregistrerSurplusGestionnaire surplus) {
        return new RegistresProductionHorsLigneAdaptateur.Commandes(productions, surplus);
    }

    /** Sources communes aux écritures : mets, lieux, denrées et environnement. */
    record SourcesProduction(MetsProduction mets, LieuxProduction lieux, DenreesProduction denrees,
                             EnvironnementProduction environnement) {
    }

    @Bean
    SourcesProduction sourcesProduction(MetsProduction mets, LieuxProduction lieux, DenreesProduction denrees,
                                        EnvironnementProduction environnement) {
        return new SourcesProduction(mets, lieux, denrees, environnement);
    }

    @Bean
    EnregistrerSurplusGestionnaire enregistrerSurplusGestionnaire(SurplusRepository surplus, ProductionRepository productions,
                                                                  ParametresProductionRepository parametres, ServicesSurplus services) {
        return new EnregistrerSurplusGestionnaire(new EnregistrerSurplusGestionnaire.Depots(surplus, productions, parametres),
                services.verifications(), new EnregistrerSurplusGestionnaire.Sources(services.sources().mets(),
                services.sources().lieux()), services.sources().environnement());
    }

    /** Vérifications et sources des écritures de surplus. */
    record ServicesSurplus(VerificationsProduction verifications, SourcesProduction sources) {
    }

    @Bean
    ServicesSurplus servicesSurplus(VerificationsProduction verifications, SourcesProduction sources) {
        return new ServicesSurplus(verifications, sources);
    }

    @Bean
    EnregistrerPerteGestionnaire.Services servicesPerte(EvaluationPerte evaluation, PublicationPerte publication,
                                                        EnvironnementProduction environnement) {
        return new EnregistrerPerteGestionnaire.Services(evaluation, publication, environnement);
    }

    @Bean
    EnregistrerPerteGestionnaire enregistrerPerteGestionnaire(PerteRepository pertes, VerificationsProduction verifications,
                                                              SourcesProduction sources, EnregistrerPerteGestionnaire.Services services) {
        return new EnregistrerPerteGestionnaire(pertes, verifications,
                new EnregistrerPerteGestionnaire.Sources(sources.mets(), sources.denrees(), sources.lieux()), services);
    }

    @Bean
    CorrigerPerteGestionnaire corrigerPerteGestionnaire(PerteRepository pertes, VerificationsProduction verifications,
                                                        EnregistrerPerteGestionnaire.Services services) {
        return new CorrigerPerteGestionnaire(pertes, verifications, services);
    }

    @Bean
    RemplacerParametresProductionGestionnaire remplacerParametresProductionGestionnaire(ParametresProductionRepository parametres,
                                                                                        Horloge horloge) {
        return new RemplacerParametresProductionGestionnaire(parametres, horloge);
    }

    @Bean
    ReferencesProductionGestionnaire referencesProductionGestionnaire(ReferencesProduction references, LieuxProduction lieux,
                                                                      SiteLisible siteLisibleProduction) {
        return new ReferencesProductionGestionnaire(references, lieux, siteLisibleProduction);
    }

    @Bean
    ListerMetsGestionnaire listerMetsProductionGestionnaire(MetsProduction mets) {
        return new ListerMetsGestionnaire(mets);
    }

    @Bean
    RechercherDenreesGestionnaire rechercherDenreesProductionGestionnaire(DenreesProduction denrees) {
        return new RechercherDenreesGestionnaire(denrees);
    }

    @Bean
    JourneeProductionGestionnaire journeeProductionGestionnaire(JourneeLecture journee, ParametresProductionLecture parametres,
                                                                SiteLisible siteLisibleProduction) {
        return new JourneeProductionGestionnaire(journee, parametres, siteLisibleProduction);
    }

    @Bean
    ListerSurplusGestionnaire listerSurplusGestionnaire(RegistresLecture registres, SiteLisible siteLisibleProduction) {
        return new ListerSurplusGestionnaire(registres, siteLisibleProduction);
    }

    @Bean
    ListerPertesGestionnaire listerPertesGestionnaire(RegistresLecture registres, SiteLisible siteLisibleProduction,
                                                      PorteeUtilisateur portee) {
        return new ListerPertesGestionnaire(registres, siteLisibleProduction, portee);
    }

    @Bean
    LireParametresProductionGestionnaire lireParametresProductionGestionnaire(ParametresProductionLecture parametres) {
        return new LireParametresProductionGestionnaire(parametres);
    }

    @Bean
    LecturesProductionAdaptateur.Depots depotsLecturesProduction(ProductionDepot productions, SurplusDepot surplus, PerteDepot pertes,
                                                                 ParametresProductionDepot parametres) {
        return new LecturesProductionAdaptateur.Depots(productions, surplus, pertes, parametres);
    }

    @Bean
    LecturesProductionAdaptateur lecturesProductionAdaptateur(LecturesProductionAdaptateur.Depots depots, PorteeLocataire portee) {
        return new LecturesProductionAdaptateur(depots, portee);
    }
}

package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.AnnulerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeciderDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeposerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ModifierDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerImputationTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerParametresTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RetirerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ServirDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DenreesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.MetsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SortiesInventaireTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandesSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.EstimerCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireImputationTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireParametresTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ListerMetsTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.MesDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.RechercherDenreesTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ReferencesTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.ChiffrageService;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EstimationCout;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureBesoin;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PreparationProposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur.DemandeTraiteurRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur.ImputationTraiteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur.LecturesTraiteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ArticleProposeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.DemandeTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.EtapeDemandeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ForfaitTypeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresImputationDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresTraiteurDepot;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du service de traiteur (VF-30) : gestionnaires, services et adaptateurs de persistance, sans état. */
@Configuration
public class ConfigurationTraiteur {

    @Bean
    DemandeTraiteurRepositoryAdaptateur.Depots depotsTraiteur(DemandeTraiteurDepot demandes, EtapeDemandeDepot etapes,
                                                             ArticleProposeDepot articles) {
        return new DemandeTraiteurRepositoryAdaptateur.Depots(demandes, etapes, articles);
    }

    @Bean
    DemandeTraiteurRepositoryAdaptateur demandeTraiteurRepository(DemandeTraiteurRepositoryAdaptateur.Depots depots,
                                                                  EntityManager entites, PorteeLocataire portee) {
        return new DemandeTraiteurRepositoryAdaptateur(depots, entites, portee);
    }

    @Bean
    ImputationTraiteurAdaptateur.Depots depotsImputationTraiteur(ParametresImputationDepot parametres, ForfaitTypeDepot forfaits) {
        return new ImputationTraiteurAdaptateur.Depots(parametres, forfaits);
    }

    @Bean
    LecturesTraiteurAdaptateur lecturesTraiteur(DemandeTraiteurRepositoryAdaptateur.Depots depots, ParametresTraiteurDepot parametres,
                                                PorteeLocataire portee) {
        return new LecturesTraiteurAdaptateur(depots, parametres, portee);
    }

    @Bean
    PorteeTraiteur porteeTraiteur(PorteeUtilisateur portee, SitesTraiteur sites) {
        return new PorteeTraiteur(portee, sites);
    }

    @Bean
    EnvironnementTraiteur environnementTraiteur(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur,
                                                UniteDeTravail unite) {
        return new EnvironnementTraiteur(horloge, generateur, publicateur, unite);
    }

    @Bean
    LectureBesoin lectureBesoinTraiteur(ReferencesTraiteur references, ParametresTraiteurRepository parametres, Horloge horloge) {
        return new LectureBesoin(references, parametres, horloge);
    }

    @Bean
    PreparationProposition preparationPropositionTraiteur(MetsTraiteur mets, DenreesTraiteur denrees) {
        return new PreparationProposition(mets, denrees);
    }

    @Bean
    EstimationCout estimationCoutTraiteur(CoutsTraiteur couts) {
        return new EstimationCout(couts);
    }

    @Bean
    DeposerDemandeGestionnaire deposerDemandeGestionnaireTraiteur(DemandeTraiteurRepository demandes, PorteeTraiteur portee,
                                                          LectureBesoin lecture, EnvironnementTraiteur environnement) {
        return new DeposerDemandeGestionnaire(demandes, portee, lecture, environnement);
    }

    @Bean
    ModifierDemandeGestionnaire modifierDemandeGestionnaireTraiteur(DemandeTraiteurRepository demandes, SitesTraiteur sites,
                                                            LectureBesoin lecture, Horloge horloge) {
        return new ModifierDemandeGestionnaire(demandes, sites, lecture, horloge);
    }

    @Bean
    AnnulerDemandeGestionnaire annulerDemandeGestionnaireTraiteur(DemandeTraiteurRepository demandes, Horloge horloge) {
        return new AnnulerDemandeGestionnaire(demandes, horloge);
    }

    @Bean
    DeciderDemandeGestionnaire deciderDemandeGestionnaireTraiteur(DemandeTraiteurRepository demandes, PorteeTraiteur portee,
                                                          DeciderDemandeGestionnaire.Services services,
                                                          EnvironnementTraiteur environnement) {
        return new DeciderDemandeGestionnaire(demandes, portee, services, environnement);
    }

    @Bean
    RetirerAvisGestionnaire retirerAvisGestionnaireTraiteur(DemandeTraiteurRepository demandes) {
        return new RetirerAvisGestionnaire(demandes);
    }

    @Bean
    DeciderDemandeGestionnaire.Services servicesDecisionTraiteur(PreparationProposition preparation, EstimationCout estimation) {
        return new DeciderDemandeGestionnaire.Services(preparation, estimation);
    }

    @Bean
    ChiffrageService chiffrageServiceTraiteur(SortiesInventaireTraiteur sorties, ImputationTraiteurRepository imputations,
                                              CoutsServiceRepository couts) {
        return new ChiffrageService(sorties, imputations, couts);
    }

    @Bean
    ServirDemandeGestionnaire servirDemandeGestionnaireTraiteur(DemandeTraiteurRepository demandes, PorteeTraiteur portee,
                                                        EnvironnementTraiteur environnement, ChiffrageService chiffrage) {
        return new ServirDemandeGestionnaire(demandes, portee, environnement, chiffrage);
    }

    @Bean
    RemplacerImputationTraiteurGestionnaire remplacerImputationTraiteurGestionnaire(ImputationTraiteurRepository imputations,
                                                                                    ReferencesTraiteur references, Horloge horloge) {
        return new RemplacerImputationTraiteurGestionnaire(imputations, new LectureImputation(references), horloge);
    }

    @Bean
    LireImputationTraiteurGestionnaire lireImputationTraiteurGestionnaire(ImputationTraiteurLecture imputations) {
        return new LireImputationTraiteurGestionnaire(imputations);
    }

    @Bean
    RemplacerParametresTraiteurGestionnaire remplacerParametresTraiteurGestionnaire(ParametresTraiteurRepository parametres,
                                                                                    Horloge horloge) {
        return new RemplacerParametresTraiteurGestionnaire(parametres, horloge);
    }

    @Bean
    ReferencesTraiteurGestionnaire referencesTraiteurGestionnaire(ReferencesTraiteur references, SitesTraiteur sites,
                                                                  PorteeUtilisateur portee, LecturesTraiteurAdaptateur lectures) {
        return new ReferencesTraiteurGestionnaire(references, sites, portee, lectures);
    }

    @Bean
    MesDemandesGestionnaire mesDemandesGestionnaireTraiteur(LecturesTraiteurAdaptateur lectures, SitesTraiteur sites) {
        return new MesDemandesGestionnaire(lectures, sites);
    }

    @Bean
    DemandesSiteGestionnaire demandesSiteGestionnaireTraiteur(LecturesTraiteurAdaptateur lectures, PorteeTraiteur portee,
                                                      AnnuaireAuteurs annuaire) {
        return new DemandesSiteGestionnaire(lectures, portee, annuaire);
    }

    @Bean
    DemandeGestionnaire demandeTraiteurGestionnaire(LecturesTraiteurAdaptateur lectures, PorteeTraiteur portee, AnnuaireAuteurs annuaire,
                                                    CoutsServiceLecture couts) {
        return new DemandeGestionnaire(lectures, portee, annuaire, couts);
    }

    @Bean
    EstimerCoutGestionnaire estimerCoutGestionnaireTraiteur(PorteeTraiteur portee, PreparationProposition preparation,
                                                    EstimationCout estimation) {
        return new EstimerCoutGestionnaire(portee, preparation, estimation);
    }

    @Bean
    ListerMetsTraiteurGestionnaire listerMetsTraiteurGestionnaire(MetsTraiteur mets) {
        return new ListerMetsTraiteurGestionnaire(mets);
    }

    @Bean
    RechercherDenreesTraiteurGestionnaire rechercherDenreesTraiteurGestionnaire(DenreesTraiteur denrees) {
        return new RechercherDenreesTraiteurGestionnaire(denrees);
    }

    @Bean
    LireParametresTraiteurGestionnaire lireParametresTraiteurGestionnaire(LecturesTraiteurAdaptateur lectures) {
        return new LireParametresTraiteurGestionnaire(lectures);
    }
}

package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AnnulerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.DeciderTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.EnvoyerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RecevoirTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesComptables;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerLotsTransferablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerMetsFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTransfertsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.RechercherDenreesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur.LecturesFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur.TransfertRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.ChargeInterneDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LigneTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.LotTransfertDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.ParametresFinanceDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.TransfertDepot;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du module finance (VF-23) : gestionnaires et collaborateurs, sans état. */
@Configuration
public class ConfigurationFinance {

    @Bean
    TransfertRepositoryAdaptateur.Depots depotsTransferts(TransfertDepot transferts, LigneTransfertDepot lignes, LotTransfertDepot lots) {
        return new TransfertRepositoryAdaptateur.Depots(transferts, lignes, lots);
    }

    @Bean
    LecturesFinanceAdaptateur.Depots depotsLecturesFinance(TransfertRepositoryAdaptateur.Depots agregat, ChargeInterneDepot charges,
                                                           ParametresFinanceDepot parametres) {
        return new LecturesFinanceAdaptateur.Depots(agregat.transferts(), agregat.lignes(), agregat.lots(), charges, parametres);
    }

    @Bean
    LecturesFinanceAdaptateur lecturesFinanceAdaptateur(LecturesFinanceAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee) {
        return new LecturesFinanceAdaptateur(depots, entites, portee);
    }

    @Bean
    AccesTransferts accesTransferts(TransfertRepository transferts, PorteeUtilisateur portee) {
        return new AccesTransferts(transferts, portee);
    }

    @Bean
    VerificationEnvoi verificationEnvoi(SitesFinance sites, ObjetsFinance objets, ReferencesFinance references, PorteeUtilisateur portee) {
        return new VerificationEnvoi(new VerificationEnvoi.Sources(sites, objets, references), portee);
    }

    @Bean
    ValorisationTransferts valorisationTransferts(StocksTransfert stocks, CoutsTransfert couts, Horloge horloge) {
        return new ValorisationTransferts(stocks, couts, horloge);
    }

    @Bean
    EnvoyerTransfertGestionnaire.Depots depotsEnvoiTransfert(TransfertRepository transferts, NumerosTransfertRepository numeros,
                                                            ParametresFinanceRepository parametres) {
        return new EnvoyerTransfertGestionnaire.Depots(transferts, numeros, parametres);
    }

    @Bean
    EnvoyerTransfertGestionnaire.Services servicesEnvoiTransfert(VerificationEnvoi verification, ValorisationTransferts valorisation,
                                                                UniteDeTravailFinance unite, ServicesCommuns communs) {
        return new EnvoyerTransfertGestionnaire.Services(verification, valorisation, unite, communs.horloge(), communs.identifiants());
    }

    /** Horloge, identifiants et publication des événements injectés (ADR 0002). */
    record ServicesCommuns(Horloge horloge, GenerateurIdentifiant identifiants, PublicateurEvenements evenements) {
    }

    @Bean
    ServicesCommuns servicesCommunsFinance(Horloge horloge, GenerateurIdentifiant identifiants, PublicateurEvenements evenements) {
        return new ServicesCommuns(horloge, identifiants, evenements);
    }

    @Bean
    EnvoyerTransfertGestionnaire envoyerTransfertGestionnaire(EnvoyerTransfertGestionnaire.Depots depots,
                                                              EnvoyerTransfertGestionnaire.Services services) {
        return new EnvoyerTransfertGestionnaire(depots, services);
    }

    @Bean
    DeciderTransfertGestionnaire deciderTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation, Horloge horloge,
                                                              UniteDeTravailFinance unite) {
        return new DeciderTransfertGestionnaire(acces, valorisation, new DeciderTransfertGestionnaire.Services(horloge, unite));
    }

    @Bean
    RecevoirTransfertGestionnaire recevoirTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation,
                                                                UniteDeTravailFinance unite, ServicesCommuns communs) {
        return new RecevoirTransfertGestionnaire(acces, valorisation,
                new RecevoirTransfertGestionnaire.Services(communs.horloge(), unite, communs.identifiants(), communs.evenements()));
    }

    @Bean
    AnnulerTransfertGestionnaire annulerTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation,
                                                              UniteDeTravailFinance unite, ServicesCommuns communs) {
        return new AnnulerTransfertGestionnaire(acces, valorisation,
                new AnnulerTransfertGestionnaire.Services(communs.horloge(), unite, communs.evenements()));
    }

    @Bean
    ListerLotsTransferablesGestionnaire listerLotsTransferablesGestionnaire(StocksTransfert stocks, SitesFinance sites,
                                                                            PorteeUtilisateur portee) {
        return new ListerLotsTransferablesGestionnaire(stocks, sites, portee);
    }

    @Bean
    RemplacerParametresFinanceGestionnaire remplacerParametresFinanceGestionnaire(ParametresFinanceRepository parametres,
                                                                                  PiecesComptables pieces, Horloge horloge) {
        return new RemplacerParametresFinanceGestionnaire(parametres, pieces, horloge);
    }

    @Bean
    ListerTransfertsGestionnaire listerTransfertsGestionnaire(TransfertLecture lecture, SitesFinance sites, PorteeUtilisateur portee) {
        return new ListerTransfertsGestionnaire(lecture, sites, portee);
    }

    @Bean
    LireTransfertGestionnaire lireTransfertGestionnaire(TransfertLecture lecture, PorteeUtilisateur portee) {
        return new LireTransfertGestionnaire(lecture, portee);
    }

    @Bean
    ReferencesFinanceGestionnaire referencesFinanceGestionnaire(ReferencesFinance references, SitesFinance sites,
                                                                ParametresFinanceLecture parametres, PorteeUtilisateur portee) {
        return new ReferencesFinanceGestionnaire(references, sites, parametres, portee);
    }

    @Bean
    RechercherDenreesFinanceGestionnaire rechercherDenreesFinanceGestionnaire(ObjetsFinance objets) {
        return new RechercherDenreesFinanceGestionnaire(objets);
    }

    @Bean
    ListerMetsFinanceGestionnaire listerMetsFinanceGestionnaire(ObjetsFinance objets) {
        return new ListerMetsFinanceGestionnaire(objets);
    }

    @Bean
    LireParametresFinanceGestionnaire lireParametresFinanceGestionnaire(ParametresFinanceLecture parametres) {
        return new LireParametresFinanceGestionnaire(parametres);
    }
}

package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.FaireAvancerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PreparerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirFactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ControlerSemaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ExporterControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.RenduControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireCommandeAFacturerGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ControleFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.RapprochementPrixFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur.ControlePrixLectureAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du contrôle des prix facturés et des demandes de crédit ou de charge (VF-21) : gestionnaires et collaborateurs, sans état. */
@Configuration
public class ConfigurationControlePrix {

    @Bean
    ControlePrixLectureAdaptateur.Registres registresControlePrix(DemandeAjustementRepository demandes, ParametresControleRepository parametres) {
        return new ControlePrixLectureAdaptateur.Registres(demandes, parametres);
    }

    @Bean
    PorteeControle porteeControle(PorteeUtilisateur portee) {
        return new PorteeControle(portee);
    }

    @Bean
    ControleFactures controleFactures(CommandesFacturation commandes, PrixFacturation prix) {
        return new ControleFactures(commandes, prix);
    }

    @Bean
    RapprochementPrixFactures rapprochementPrixFactures(FactureRepository factures, ControleFactures controle) {
        return new RapprochementPrixFactures(factures, controle);
    }

    @Bean
    SaisirFactureGestionnaire.Services servicesSaisieFacture(PorteeControle portee, Horloge horloge, GenerateurIdentifiant identifiants,
                                                             PublicateurEvenements evenements) {
        return new SaisirFactureGestionnaire.Services(portee, horloge, identifiants, evenements);
    }

    @Bean
    SaisirFactureGestionnaire saisirFactureGestionnaire(FactureRepository factures,
                                                        SaisirFactureGestionnaire.Sources sources, SaisirFactureGestionnaire.Services services) {
        return new SaisirFactureGestionnaire(factures, sources, services);
    }

    @Bean
    SaisirFactureGestionnaire.Sources sourcesSaisieFacture(CommandesFacturation commandes, FournisseursFacturation fournisseurs,
                                                           TauxEnVigueur taux) {
        return new SaisirFactureGestionnaire.Sources(commandes, fournisseurs, taux);
    }

    @Bean
    PreparerDemandeGestionnaire.Depots depotsPreparationDemande(FactureRepository factures, DemandeAjustementRepository demandes,
                                                                NumerosDemandeRepository numeros, ParametresControleRepository parametres) {
        return new PreparerDemandeGestionnaire.Depots(factures, demandes, numeros, parametres);
    }

    @Bean
    PreparerDemandeGestionnaire.Services servicesPreparationDemande(ControleFactures controle, PorteeControle portee,
                                                                    UniteDeTravailFinance unite, SaisirFactureGestionnaire.Services communs) {
        return new PreparerDemandeGestionnaire.Services(controle, portee, unite, communs.horloge(), communs.identifiants());
    }

    @Bean
    PreparerDemandeGestionnaire preparerDemandeGestionnaire(PreparerDemandeGestionnaire.Depots depots,
                                                            PreparerDemandeGestionnaire.Services services) {
        return new PreparerDemandeGestionnaire(depots, services);
    }

    @Bean
    FaireAvancerDemandeGestionnaire.Services servicesAvancementDemande(PorteeControle portee, Horloge horloge, UniteDeTravailFinance unite,
                                                                        PublicateurEvenements evenements) {
        return new FaireAvancerDemandeGestionnaire.Services(portee, horloge, unite, evenements);
    }

    @Bean
    FaireAvancerDemandeGestionnaire faireAvancerDemandeGestionnaire(DemandeAjustementRepository demandes,
                                                                    ParametresControleRepository parametres,
                                                                    FaireAvancerDemandeGestionnaire.Services services) {
        return new FaireAvancerDemandeGestionnaire(demandes, parametres, services);
    }

    @Bean
    RemplacerParametresControleGestionnaire remplacerParametresControleGestionnaire(ParametresControleRepository parametres, Horloge horloge) {
        return new RemplacerParametresControleGestionnaire(parametres, horloge);
    }

    @Bean
    ProjectionControle projectionControle(ControlePrixLecture lecture, SitesFinance sites) {
        return new ProjectionControle(lecture, sites);
    }

    @Bean
    ControlerSemaineGestionnaire controlerSemaineGestionnaire(FactureRepository factures, ControleFactures controle,
                                                              ProjectionControle projection, PorteeControle portee) {
        return new ControlerSemaineGestionnaire(factures, controle, projection, portee);
    }

    @Bean
    ExporterControleGestionnaire exporterControleGestionnaire(ControlerSemaineGestionnaire controle, RenduControlePrix rendu) {
        return new ExporterControleGestionnaire(controle, rendu);
    }

    @Bean
    ReferencesControleGestionnaire.Contexte contexteReferencesControle(Horloge horloge, DeviseTenue tenue) {
        return new ReferencesControleGestionnaire.Contexte(horloge, tenue);
    }

    @Bean
    ReferencesControleGestionnaire referencesControleGestionnaire(ControlePrixLecture lecture, SitesFinance sites, PorteeControle portee,
                                                                  ReferencesControleGestionnaire.Contexte contexte) {
        return new ReferencesControleGestionnaire(lecture, sites, portee, contexte);
    }

    @Bean
    LireCommandeAFacturerGestionnaire lireCommandeAFacturerGestionnaire(CommandesFacturation commandes, FournisseursFacturation fournisseurs,
                                                                        SitesFinance sites, PorteeControle portee) {
        return new LireCommandeAFacturerGestionnaire(commandes, fournisseurs, sites, portee);
    }

    @Bean
    ListerDemandesGestionnaire listerDemandesGestionnaire(ControlePrixLecture lecture, PorteeControle portee) {
        return new ListerDemandesGestionnaire(lecture, portee);
    }

    @Bean
    LireDemandeGestionnaire lireDemandeGestionnaire(ControlePrixLecture lecture, PorteeControle portee) {
        return new LireDemandeGestionnaire(lecture, portee);
    }

    @Bean
    LireParametresControleGestionnaire lireParametresControleGestionnaire(ControlePrixLecture lecture) {
        return new LireParametresControleGestionnaire(lecture);
    }
}

package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AnnulerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConfirmerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConsignerSortEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.EtablirAvenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.RenvoyerBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.ServicesCycle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur.SortEnvoisCommandesAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Assemblage du cycle de vie des commandes (VF-92, ADR 0206) : confirmation, annulation, avenant, renvoi d'un bon en échec, et
 * consignation du sort des envois signalé par les modules qui les font.
 */
@Configuration
public class ConfigurationCycleDeVieCommandes {

    @Bean
    ServicesCycle servicesCycleCommande(Horloge horloge, GenerateurIdentifiant generateur, UniteDeTravail unite, ServicesCycle.Diffusion diffusion) {
        return new ServicesCycle(horloge, generateur, unite, diffusion);
    }

    @Bean
    ServicesCycle.Diffusion diffusionCycleCommande(PublicateurEvenements publicateur, CanalFournisseurLecture canaux) {
        return new ServicesCycle.Diffusion(publicateur, canaux);
    }

    @Bean
    ConfirmerCommandeGestionnaire confirmerCommandeGestionnaire(AccesCommandes acces, Horloge horloge) {
        return new ConfirmerCommandeGestionnaire(acces, horloge);
    }

    @Bean
    AnnulerCommandeGestionnaire annulerCommandeGestionnaire(AccesCommandes acces, ReceptionRepository receptions, ServicesCycle services) {
        return new AnnulerCommandeGestionnaire(acces, receptions, services);
    }

    @Bean
    EtablirAvenantGestionnaire etablirAvenantGestionnaire(AccesCommandes acces, ReceptionRepository receptions, AvenantRepository avenants,
                                                          ServicesCycle services) {
        return new EtablirAvenantGestionnaire(acces, new EtablirAvenantGestionnaire.Ecriture(receptions, avenants), services);
    }

    @Bean
    RenvoyerBonGestionnaire renvoyerBonGestionnaire(AccesCommandes acces, ServicesCycle services) {
        return new RenvoyerBonGestionnaire(acces, services);
    }

    /** Port publié aux modules qui envoient les bons (notification), et sort des envois par API. */
    @Bean
    SortEnvoisCommandesAdaptateur sortEnvoisCommandes(ConsignerSortEnvoiGestionnaire consignation, PlatformTransactionManager transactions) {
        return new SortEnvoisCommandesAdaptateur(consignation::traiter, transactions);
    }

    @Bean
    ConsignerSortEnvoiGestionnaire consignerSortEnvoiGestionnaire(CommandeRepository commandes, Horloge horloge) {
        return new ConsignerSortEnvoiGestionnaire(commandes, horloge);
    }
}

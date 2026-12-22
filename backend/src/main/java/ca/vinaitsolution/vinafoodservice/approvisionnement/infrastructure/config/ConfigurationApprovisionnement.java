package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AttesterReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.CommencerReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConstaterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerReceptionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ReferencesReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.validator.ConstatValidation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.DeciderCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ModifierQuantiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PreparerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ReglerCanalGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.SoumettreCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.MenusApprouves;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RecettesServies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RenduBonPdf;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.BonCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.CalculerBesoinsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCanalGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerCommandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerFournisseursGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.Annuaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CalculDesBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.VisibiliteCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueRepartitionPartsEgales;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.CalculBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.PreparationLignes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur.CommandeRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur.ReceptionRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.ConstatReceptionDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.ReceptionDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.RemboursementDepot;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Assemblage du module approvisionnement : stratégies retenues (répartition à parts égales, offre la moins chère, ADR 0122), services
 * et gestionnaires.
 */
@Configuration
public class ConfigurationApprovisionnement {

    @Bean
    CommandeRepositoryAdaptateur.Depots depotsCommande(CommandeDepot commandes, LigneCommandeDepot lignes) {
        return new CommandeRepositoryAdaptateur.Depots(commandes, lignes);
    }

    @Bean
    ReceptionRepositoryAdaptateur.Depots depotsReception(ReceptionDepot receptions, ConstatReceptionDepot constats,
                                                         RemboursementDepot remboursements, LigneCommandeDepot lignes) {
        return new ReceptionRepositoryAdaptateur.Depots(receptions, constats, remboursements, lignes);
    }

    @Bean
    CalculDesBesoins calculDesBesoins(CalculDesBesoins.Plats plats, StocksDisponibles stocks, QuantitesEnAttente enAttente) {
        return new CalculDesBesoins(plats, new CalculDesBesoins.Retranchements(stocks, enAttente),
                new CalculBesoins(new PolitiqueRepartitionPartsEgales()));
    }

    @Bean
    CalculDesBesoins.Plats platsBesoins(MenusApprouves menus, PresencesPrevues presences, RecettesServies recettes,
                                       DenreesApprovisionnement denrees) {
        return new CalculDesBesoins.Plats(menus, presences, recettes, denrees);
    }

    @Bean
    AccesCommandes accesCommande(CommandeRepository commandes, PorteeUtilisateur portee) {
        return new AccesCommandes(commandes, portee);
    }

    @Bean
    VisibiliteCommandes visibiliteCommandes(PorteeUtilisateur portee) {
        return new VisibiliteCommandes(portee);
    }

    @Bean
    Annuaire annuaireApprovisionnement(SitesApprovisionnement sites, FournisseursApprovisionnement fournisseurs) {
        return new Annuaire(sites, fournisseurs);
    }

    @Bean
    CalculerBesoinsGestionnaire calculerBesoinsGestionnaire(CalculDesBesoins calcul, SitesApprovisionnement sites, PorteeUtilisateur portee,
                                                            Horloge horloge) {
        return new CalculerBesoinsGestionnaire(calcul, sites, portee, horloge);
    }

    @Bean
    ListerFournisseursGestionnaire listerFournisseursApprovisionnementGestionnaire(FournisseursApprovisionnement fournisseurs,
                                                                                   SitesApprovisionnement sites, PorteeUtilisateur portee,
                                                                                   Horloge horloge) {
        return new ListerFournisseursGestionnaire(fournisseurs, sites, portee, horloge);
    }

    @Bean
    ListerCommandesGestionnaire listerCommandesGestionnaire(CommandeLecture lecture, VisibiliteCommandes visibilite, Annuaire annuaire) {
        return new ListerCommandesGestionnaire(lecture, visibilite, annuaire);
    }

    @Bean
    LireCommandeGestionnaire lireCommandeGestionnaire(CommandeLecture lecture, VisibiliteCommandes visibilite, Annuaire annuaire) {
        return new LireCommandeGestionnaire(lecture, visibilite, annuaire);
    }

    @Bean
    BonCommandeGestionnaire bonCommandeGestionnaire(LireCommandeGestionnaire lecture, RenduBonPdf rendu) {
        return new BonCommandeGestionnaire(lecture, rendu);
    }

    @Bean
    LireCanalGestionnaire lireCanalGestionnaire(CanalFournisseurLecture canaux, FournisseursApprovisionnement fournisseurs,
                                                PorteeUtilisateur portee) {
        return new LireCanalGestionnaire(canaux, fournisseurs, portee);
    }

    @Bean
    PreparerCommandeGestionnaire preparerCommandeGestionnaire(PreparerCommandeGestionnaire.Sources sources,
                                                              PreparerCommandeGestionnaire.Ecriture ecriture,
                                                              PreparerCommandeGestionnaire.Services services) {
        return new PreparerCommandeGestionnaire(sources, ecriture, services);
    }

    @Bean
    PreparerCommandeGestionnaire.Sources sourcesPreparation(CalculDesBesoins besoins, OffresFournisseur offres,
                                                           FournisseursApprovisionnement fournisseurs, SitesApprovisionnement sites) {
        return new PreparerCommandeGestionnaire.Sources(besoins, offres, fournisseurs, sites);
    }

    @Bean
    PreparerCommandeGestionnaire.Ecriture ecriturePreparation(NumerosCommandeRepository numeros, CommandeRepository commandes) {
        return new PreparerCommandeGestionnaire.Ecriture(new PreparationLignes(new PolitiqueOffreLaMoinsChere()), numeros, commandes);
    }

    @Bean
    PreparerCommandeGestionnaire.Services servicesPreparation(PorteeUtilisateur portee, Horloge horloge, GenerateurIdentifiant generateur) {
        return new PreparerCommandeGestionnaire.Services(portee, horloge, generateur);
    }

    @Bean
    ModifierQuantiteGestionnaire modifierQuantiteGestionnaire(AccesCommandes acces, Horloge horloge) {
        return new ModifierQuantiteGestionnaire(acces, horloge);
    }

    @Bean
    SoumettreCommandeGestionnaire soumettreCommandeGestionnaire(AccesCommandes acces, Horloge horloge) {
        return new SoumettreCommandeGestionnaire(acces, horloge);
    }

    @Bean
    DeciderCommandeGestionnaire.Services servicesDecision(Horloge horloge, UniteDeTravail unite, PublicateurEvenements publicateur) {
        return new DeciderCommandeGestionnaire.Services(horloge, unite, publicateur);
    }

    @Bean
    DeciderCommandeGestionnaire deciderCommandeGestionnaire(AccesCommandes acces, CanalFournisseurLecture canaux,
                                                            DeciderCommandeGestionnaire.Services services) {
        return new DeciderCommandeGestionnaire(acces, canaux, services);
    }

    @Bean
    ReglerCanalGestionnaire reglerCanalGestionnaire(CanalFournisseurRepository canaux, FournisseursApprovisionnement fournisseurs,
                                                    PorteeUtilisateur portee, Horloge horloge) {
        return new ReglerCanalGestionnaire(canaux, fournisseurs, new ReglerCanalGestionnaire.Services(portee, horloge));
    }

    @Bean
    AccesReceptions accesReceptions(ReceptionRepository receptions, PorteeUtilisateur portee) {
        return new AccesReceptions(receptions, portee);
    }

    @Bean
    CommencerReceptionGestionnaire commencerReceptionGestionnaire(AccesCommandes acces, ReceptionRepository receptions, Horloge horloge,
                                                                  GenerateurIdentifiant generateur) {
        return new CommencerReceptionGestionnaire(acces, receptions, new CommencerReceptionGestionnaire.Services(horloge, generateur));
    }

    @Bean
    ConstaterArticleGestionnaire constaterArticleGestionnaire(AccesReceptions acces, ReferencesApprovisionnement references,
                                                              Horloge horloge) {
        return new ConstaterArticleGestionnaire(acces, new ConstatValidation(references), horloge);
    }

    @Bean
    AttesterReceptionGestionnaire attesterReceptionGestionnaire(AccesReceptions acces, CanalFournisseurLecture canaux,
                                                                DeciderCommandeGestionnaire.Services services) {
        return new AttesterReceptionGestionnaire(acces, canaux, new AttesterReceptionGestionnaire.Services(services.horloge(),
                services.unite(), services.publicateur()));
    }

    @Bean
    LireReceptionGestionnaire lireReceptionGestionnaire(LireCommandeGestionnaire commandes, ReceptionLecture receptions,
                                                        AvisLivraisonPublies avis) {
        return new LireReceptionGestionnaire(commandes, receptions, avis);
    }

    @Bean
    ListerReceptionsGestionnaire listerReceptionsGestionnaire(ListerCommandesGestionnaire commandes, ReceptionLecture receptions) {
        return new ListerReceptionsGestionnaire(commandes, receptions);
    }

    @Bean
    ReferencesReceptionGestionnaire referencesReceptionGestionnaire(ReferencesApprovisionnement references) {
        return new ReferencesReceptionGestionnaire(references);
    }
}

package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ChargerDonneesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirCorrespondanceComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RelancerEnvoiComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RemplacerProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RetirerCorrespondanceComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesComptablesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TesterConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DenreesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DonneesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SitesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerChargementsComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerCorrespondancesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerObjetsInternesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerRejetsChargementGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ImportComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurComptableFictifAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurSapBtpAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur.DonneesComptablesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur.EnvoisComptablesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.SecretsConnecteurs;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * Assemblage du connecteur financier (VF-27, ADR 0161 et 0162) : stratégies offertes (SAP BTP OData v4, démonstration), services
 * d'import et d'expédition, gestionnaires et ports publiés à la finance. La cible des imports est publiée par la finance ; integration
 * n'en nomme aucune implémentation.
 */
@Configuration
public class ConfigurationEchangesComptables {

    @Bean
    ClientODataComptable clientODataComptable(ClientHttpEchanges client, SecretsConnecteurs secrets, ListeHotesAutorisesRepository hotes,
                                              JsonMapper json) {
        return new ClientODataComptable(client, secrets, hotes, json);
    }

    @Bean
    PasserelleComptable passerelleSapBtp(ClientODataComptable odata, ProfilODataRepository profils) {
        return new ConnecteurSapBtpAdaptateur(odata, profils);
    }

    @Bean
    PasserelleComptable passerelleComptableFictive(Horloge horloge) {
        return new ConnecteurComptableFictifAdaptateur(horloge);
    }

    @Bean
    PasserellesComptables passerellesComptables(List<PasserelleComptable> strategies) {
        return new PasserellesComptables(strategies);
    }

    @Bean
    SuiviComptable suiviComptable(ConnecteurComptableRepository connecteurs, Horloge horloge) {
        return new SuiviComptable(connecteurs, horloge, PolitiqueResilience.PAR_DEFAUT);
    }

    @Bean
    ImportComptable.Sources sourcesImportComptable(PasserellesComptables passerelles, CorrespondanceRepository correspondances) {
        return new ImportComptable.Sources(passerelles, correspondances);
    }

    @Bean
    ImportComptable.Journal journalImportComptable(ChargementComptableRepository chargements, GenerateurIdentifiant identifiants,
                                                   Horloge horloge) {
        return new ImportComptable.Journal(chargements, identifiants, horloge);
    }

    @Bean
    ImportComptable importComptable(ImportComptable.Sources sources, CibleComptable cible, SuiviComptable suivi,
                                    ImportComptable.Journal journal) {
        return new ImportComptable(sources, cible, suivi, journal);
    }

    @Bean
    ExpeditionComptable.Sources sourcesExpeditionComptable(PasserellesComptables passerelles, CorrespondanceRepository correspondances) {
        return new ExpeditionComptable.Sources(passerelles, correspondances);
    }

    @Bean
    ExpeditionComptable.Suivi suiviExpeditionComptable(SuiviComptable suivi, Horloge horloge) {
        return new ExpeditionComptable.Suivi(suivi, horloge);
    }

    @Bean
    ExpeditionComptable expeditionComptable(ConnecteurComptableRepository connecteurs, EnvoiComptableRepository envois,
                                            ExpeditionComptable.Sources sources, ExpeditionComptable.Suivi suivi) {
        return new ExpeditionComptable(connecteurs, envois, sources, suivi);
    }

    @Bean
    ReglerConnecteurComptableGestionnaire.Services servicesReglageComptable(PorteeEchanges portee, PasserellesComptables passerelles,
                                                                            Horloge horloge) {
        return new ReglerConnecteurComptableGestionnaire.Services(portee, passerelles, horloge);
    }

    @Bean
    ReglerConnecteurComptableGestionnaire reglerConnecteurComptableGestionnaire(ConnecteurComptableRepository connecteurs,
                                                                                ListeHotesAutorisesRepository hotes,
                                                                                ReglerConnecteurComptableGestionnaire.Services services) {
        return new ReglerConnecteurComptableGestionnaire(connecteurs, hotes, services);
    }

    @Bean
    DefinirCorrespondanceComptableGestionnaire.Objets objetsCorrespondance(SitesComptables sites, FournisseursConnectables fournisseurs,
                                                                           DenreesComptables denrees) {
        return new DefinirCorrespondanceComptableGestionnaire.Objets(sites, fournisseurs, denrees);
    }

    @Bean
    DefinirCorrespondanceComptableGestionnaire definirCorrespondanceComptableGestionnaire(CorrespondanceRepository correspondances,
                                                                        DefinirCorrespondanceComptableGestionnaire.Objets objets,
                                                                        PorteeEchanges portee) {
        return new DefinirCorrespondanceComptableGestionnaire(correspondances, objets, portee);
    }

    @Bean
    RetirerCorrespondanceComptableGestionnaire retirerCorrespondanceComptableGestionnaire(CorrespondanceRepository correspondances, PorteeEchanges portee) {
        return new RetirerCorrespondanceComptableGestionnaire(correspondances, portee);
    }

    @Bean
    ChargerDonneesComptablesGestionnaire chargerDonneesComptablesGestionnaire(ConnecteurComptableRepository connecteurs,
                                                                              ImportComptable importation, PorteeEchanges portee) {
        return new ChargerDonneesComptablesGestionnaire(connecteurs, importation, portee);
    }

    @Bean
    TesterConnecteurComptableGestionnaire testerConnecteurComptableGestionnaire(ConnecteurComptableRepository connecteurs,
                                                                                PasserellesComptables passerelles, SuiviComptable suivi,
                                                                                PorteeEchanges portee) {
        return new TesterConnecteurComptableGestionnaire(connecteurs, passerelles, suivi, portee);
    }

    @Bean
    RelancerEnvoiComptableGestionnaire relancerEnvoiComptableGestionnaire(EnvoiComptableRepository envois, PorteeEchanges portee,
                                                                          Horloge horloge) {
        return new RelancerEnvoiComptableGestionnaire(envois, portee, horloge);
    }

    @Bean
    ProgrammerEnvoiComptableGestionnaire programmerEnvoiComptableGestionnaire(ConnecteurComptableRepository connecteurs,
                                                                              EnvoiComptableRepository envois,
                                                                              GenerateurIdentifiant identifiants, Horloge horloge) {
        return new ProgrammerEnvoiComptableGestionnaire(connecteurs, envois, identifiants, horloge);
    }

    @Bean
    ServirEchangesComptablesDusGestionnaire.Sources sourcesEchangesComptablesDus(ConnecteurComptableRepository connecteurs,
                                                                                 EnvoiComptableRepository envois) {
        return new ServirEchangesComptablesDusGestionnaire.Sources(connecteurs, envois);
    }

    @Bean
    ServirEchangesComptablesDusGestionnaire servirEchangesComptablesDusGestionnaire(ServirEchangesComptablesDusGestionnaire.Sources sources,
                                                                                    ImportComptable importation,
                                                                                    ExpeditionComptable expedition, Horloge horloge) {
        return new ServirEchangesComptablesDusGestionnaire(sources, importation, expedition, horloge);
    }

    /** Port publié à la finance : la boîte d'envoi comptable (I7, I9). */
    @Bean
    EnvoisComptables envoisComptables(ProgrammerEnvoiComptableGestionnaire programmation) {
        return new EnvoisComptablesAdaptateur(programmation);
    }

    /** Port publié à la finance : fraîcheur des données comptables (maquette 18). */
    @Bean
    DonneesComptables donneesComptables(ConnecteurComptableRepository connecteurs, ChargementComptableRepository chargements) {
        return new DonneesComptablesAdaptateur(connecteurs, chargements);
    }

    @Bean
    LireProfilODataGestionnaire lireProfilODataGestionnaire(ProfilODataRepository profils, PorteeEchanges portee) {
        return new LireProfilODataGestionnaire(profils, portee);
    }

    @Bean
    RemplacerProfilODataGestionnaire remplacerProfilODataGestionnaire(ProfilODataRepository profils, PorteeEchanges portee,
                                                                      Horloge horloge) {
        return new RemplacerProfilODataGestionnaire(profils, portee, horloge);
    }

    @Bean
    LireConnecteurComptableGestionnaire lireConnecteurComptableGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        return new LireConnecteurComptableGestionnaire(lecture, portee);
    }

    @Bean
    ListerCorrespondancesComptablesGestionnaire listerCorrespondancesComptablesGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        return new ListerCorrespondancesComptablesGestionnaire(lecture, portee);
    }

    @Bean
    ListerEnvoisComptablesGestionnaire listerEnvoisComptablesGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        return new ListerEnvoisComptablesGestionnaire(lecture, portee);
    }

    @Bean
    ListerChargementsComptablesGestionnaire listerChargementsComptablesGestionnaire(ConnecteurComptableLecture lecture,
                                                                                    PorteeEchanges portee) {
        return new ListerChargementsComptablesGestionnaire(lecture, portee);
    }

    @Bean
    ListerRejetsChargementGestionnaire listerRejetsChargementGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        return new ListerRejetsChargementGestionnaire(lecture, portee);
    }

    @Bean
    ListerProtocolesComptablesGestionnaire listerProtocolesComptablesGestionnaire(PasserellesComptables passerelles,
                                                                                  PorteeEchanges portee) {
        return new ListerProtocolesComptablesGestionnaire(passerelles, portee);
    }

    @Bean
    ListerObjetsInternesGestionnaire listerObjetsInternesGestionnaire(SitesComptables sites, FournisseursConnectables fournisseurs,
                                                                      PorteeEchanges portee) {
        return new ListerObjetsInternesGestionnaire(sites, fournisseurs, portee);
    }
}

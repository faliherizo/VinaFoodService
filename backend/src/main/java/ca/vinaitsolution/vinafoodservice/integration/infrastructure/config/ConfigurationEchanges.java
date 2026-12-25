package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirHotesAutorisesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReprendreEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RetirerEnvoisBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RecevoirAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RelancerEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TesterConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TirerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ContenusBons;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureAvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SignaturesAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireHotesAutorisesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEchangesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisBonsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerFournisseursConnectablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.AuthentificationAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionBons;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.RapprochementAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur.ConnecteurFictifAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur.ConnecteurRestJsonAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur.ContenusBonsAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur.LectureAvisLivraisonAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesCoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur.AvisLivraisonPubliesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur.EnvoisBonsAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsAwsAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsLocalAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur.SignaturesAvisAdaptateur;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClientBuilder;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Assemblage des échanges fournisseurs (VF-28, ADR 0157 et 0158) : stratégies offertes (API REST JSON, démonstration), secrets du coffre
 * lus à chaud (VF-61, ADR 0188 : le coffre est une donnée de configuration, jamais une condition du code métier), client HTTP borné, services et gestionnaires. La cible des listes de prix et les commandes attendues sont publiées par la tarification
 * et l'approvisionnement ; integration n'en nomme aucune implémentation.
 */
@Configuration
public class ConfigurationEchanges {

    static final Duration DELAI_COFFRE = Duration.ofSeconds(5);

    @Bean
    CoffreSecrets coffreSecrets(ProprietesEchanges echanges, ProprietesCoffreSecrets coffre, JsonMapper json) {
        return switch (coffre.type()) {
            case LOCAL -> new CoffreSecretsLocalAdaptateur(echanges.secrets().isEmpty() ? Map.of()
                    : json.readValue(echanges.secrets(), new TypeReference<Map<String, String>>() {
                    }));
            case AWS -> new CoffreSecretsAwsAdaptateur(clientSecretsManager(coffre), coffre.prefixe());
        };
    }

    /**
     * Justificatifs de la chaîne par défaut d'AWS (rôle de la tâche en exploitation), même transport que le stockage objet ; chaque
     * lecture, reprises du SDK comprises, est bornée à {@code DELAI_COFFRE} : au-delà, le coffre est injoignable.
     */
    static SecretsManagerClient clientSecretsManager(ProprietesCoffreSecrets coffre) {
        SecretsManagerClientBuilder construction = SecretsManagerClient.builder().region(Region.of(coffre.region()))
                .httpClient(UrlConnectionHttpClient.create()).overrideConfiguration(reglage -> reglage.apiCallTimeout(DELAI_COFFRE));
        coffre.pointAccesDeclare().ifPresent(construction::endpointOverride);
        return construction.build();
    }

    @Bean
    SecretsConnecteurs secretsConnecteurs(CoffreSecrets coffre, Horloge horloge, ProprietesCoffreSecrets proprietes) {
        return new SecretsConnecteurs(coffre, horloge, new SecretsConnecteurs.Reglages(proprietes.garde(), proprietes.relectureMinimale()));
    }

    @Bean
    ClientHttpEchanges clientHttpEchanges(ProprietesEchanges proprietes) {
        return new ClientHttpEchanges(new ClientHttpEchanges.Reglages(proprietes.delaiConnexion(), proprietes.delaiReponse(),
                proprietes.tailleReponse(), proprietes.reseauInterneAdmis()));
    }

    @Bean
    ConnecteurFournisseur connecteurRestJson(ClientHttpEchanges client, SecretsConnecteurs secrets, ListeHotesAutorisesRepository hotes,
                                             JsonMapper json) {
        return new ConnecteurRestJsonAdaptateur(client, secrets, hotes, json);
    }

    @Bean
    ConnecteurFournisseur connecteurFictif(JsonMapper json, Horloge horloge) {
        return new ConnecteurFictifAdaptateur(json, horloge);
    }

    @Bean
    SignaturesAvis signaturesAvis(SecretsConnecteurs secrets) {
        return new SignaturesAvisAdaptateur(secrets);
    }

    @Bean
    LectureAvisLivraison lectureAvisLivraison(JsonMapper json) {
        return new LectureAvisLivraisonAdaptateur(json);
    }

    @Bean
    ContenusBons contenusBons(JsonMapper json) {
        return new ContenusBonsAdaptateur(json);
    }

    @Bean
    ConnecteursDisponibles connecteursDisponibles(List<ConnecteurFournisseur> strategies) {
        return new ConnecteursDisponibles(strategies);
    }

    @Bean
    PorteeEchanges porteeEchanges(PorteeUtilisateur portee) {
        return new PorteeEchanges(portee);
    }

    @Bean
    SuiviEchanges suiviEchanges(ConnecteurRepository connecteurs, EchangeRepository journal, Horloge horloge) {
        return new SuiviEchanges(connecteurs, journal, horloge, PolitiqueResilience.PAR_DEFAUT);
    }

    @Bean
    TirageListesPrix.Planning planningTirages(ConnecteurRepository connecteurs, Horloge horloge) {
        return new TirageListesPrix.Planning(connecteurs, horloge);
    }

    @Bean
    TirageListesPrix tirageListesPrix(ConnecteursDisponibles disponibles, CibleListesPrix cible, SuiviEchanges suivi,
                                      TirageListesPrix.Planning planning) {
        return new TirageListesPrix(disponibles, cible, suivi, planning);
    }

    @Bean
    ExpeditionBons.Suivi suiviExpeditions(SuiviEchanges suivi, Horloge horloge, PublicateurEvenements publicateur) {
        return new ExpeditionBons.Suivi(suivi, horloge, publicateur);
    }

    @Bean
    ExpeditionBons expeditionBons(ConnecteurRepository connecteurs, EnvoiBonRepository envois, ConnecteursDisponibles disponibles,
                                  ExpeditionBons.Suivi suivi) {
        return new ExpeditionBons(connecteurs, envois, disponibles, suivi);
    }

    @Bean
    RapprochementAvis rapprochementAvis(CommandesAttendues commandes) {
        return new RapprochementAvis(commandes);
    }

    @Bean
    ReglerConnecteurGestionnaire.Services servicesReglageConnecteur(PorteeEchanges portee, ConnecteursDisponibles disponibles,
                                                                     Horloge horloge) {
        return new ReglerConnecteurGestionnaire.Services(portee, disponibles, horloge);
    }

    @Bean
    ReglerConnecteurGestionnaire reglerConnecteurGestionnaire(ConnecteurRepository connecteurs, ListeHotesAutorisesRepository hotes,
                                                              FournisseursConnectables fournisseurs,
                                                              ReglerConnecteurGestionnaire.Services services) {
        return new ReglerConnecteurGestionnaire(connecteurs, hotes, fournisseurs, services);
    }

    @Bean
    DefinirHotesAutorisesGestionnaire definirHotesAutorisesGestionnaire(ListeHotesAutorisesRepository hotes, PorteeEchanges portee,
                                                                        Horloge horloge) {
        return new DefinirHotesAutorisesGestionnaire(hotes, portee, horloge);
    }

    @Bean
    TirerListePrixGestionnaire tirerListePrixGestionnaire(ConnecteurRepository connecteurs, TirageListesPrix tirage, PorteeEchanges portee) {
        return new TirerListePrixGestionnaire(connecteurs, tirage, portee);
    }

    @Bean
    TesterConnecteurGestionnaire testerConnecteurGestionnaire(ConnecteurRepository connecteurs, ConnecteursDisponibles disponibles,
                                                              SuiviEchanges suivi, PorteeEchanges portee) {
        return new TesterConnecteurGestionnaire(connecteurs, disponibles, suivi, portee);
    }

    @Bean
    ProgrammerEnvoiBonGestionnaire.Outils outilsProgrammationEnvois(GenerateurIdentifiant generateur, Horloge horloge) {
        return new ProgrammerEnvoiBonGestionnaire.Outils(generateur, horloge);
    }

    @Bean
    ProgrammerEnvoiBonGestionnaire programmerEnvoiBonGestionnaire(ConnecteurRepository connecteurs, EnvoiBonRepository envois,
                                                                  ContenusBons contenus, ProgrammerEnvoiBonGestionnaire.Outils outils) {
        return new ProgrammerEnvoiBonGestionnaire(connecteurs, envois, contenus, outils);
    }

    /** Port publié à l'approvisionnement (EF-37). */
    @Bean
    EnvoisBons envoisBons(ProgrammerEnvoiBonGestionnaire programmation, ReprendreEnvoiBonGestionnaire reprise,
                          RetirerEnvoisBonGestionnaire retrait) {
        return new EnvoisBonsAdaptateur(programmation, reprise, retrait);
    }

    @Bean
    RetirerEnvoisBonGestionnaire retirerEnvoisBonGestionnaire(EnvoiBonRepository envois) {
        return new RetirerEnvoisBonGestionnaire(envois);
    }

    @Bean
    ReprendreEnvoiBonGestionnaire reprendreEnvoiBonGestionnaire(EnvoiBonRepository envois, ProgrammerEnvoiBonGestionnaire programmation,
                                                                Horloge horloge) {
        return new ReprendreEnvoiBonGestionnaire(envois, programmation, horloge);
    }

    @Bean
    ServirEchangesDusGestionnaire.Sources sourcesEchangesDus(ConnecteurRepository connecteurs, EnvoiBonRepository envois) {
        return new ServirEchangesDusGestionnaire.Sources(connecteurs, envois);
    }

    @Bean
    ServirEchangesDusGestionnaire servirEchangesDusGestionnaire(ServirEchangesDusGestionnaire.Sources sources, TirageListesPrix tirage,
                                                                ExpeditionBons expedition, Horloge horloge) {
        return new ServirEchangesDusGestionnaire(sources, tirage, expedition, horloge);
    }

    @Bean
    RelancerEnvoiGestionnaire relancerEnvoiGestionnaire(EnvoiBonRepository envois, PorteeEchanges portee, Horloge horloge) {
        return new RelancerEnvoiGestionnaire(envois, portee, horloge);
    }

    @Bean
    AuthentificationAvis authentificationAvis(RegistreLocataires registre, ConnecteurRepository connecteurs, SignaturesAvis signatures,
                                              Horloge horloge) {
        return new AuthentificationAvis(registre, connecteurs, signatures, horloge);
    }

    @Bean
    RecevoirAvisGestionnaire.Sources sourcesAvis(LectureAvisLivraison lecture, CommandesAttendues commandes,
                                                 RapprochementAvis rapprochement) {
        return new RecevoirAvisGestionnaire.Sources(lecture, commandes, rapprochement);
    }

    @Bean
    RecevoirAvisGestionnaire recevoirAvisGestionnaire(AuthentificationAvis authentification, RecevoirAvisGestionnaire.Sources sources,
                                                      RecevoirAvisGestionnaire.Ecriture ecriture) {
        return new RecevoirAvisGestionnaire(authentification, sources, ecriture);
    }

    @Bean
    RecevoirAvisGestionnaire.Ecriture ecritureAvis(AvisLivraisonRepository avis, SuiviEchanges suivi, GenerateurIdentifiant generateur,
                                                   Horloge horloge) {
        return new RecevoirAvisGestionnaire.Ecriture(avis, suivi, generateur, horloge);
    }

    @Bean
    ListerConnecteursGestionnaire listerConnecteursGestionnaire(ConnecteurLecture lecture, FournisseursConnectables fournisseurs,
                                                                PorteeEchanges portee) {
        return new ListerConnecteursGestionnaire(lecture, fournisseurs, portee);
    }

    @Bean
    LireConnecteurGestionnaire lireConnecteurGestionnaire(ConnecteurLecture lecture, PorteeEchanges portee) {
        return new LireConnecteurGestionnaire(lecture, portee);
    }

    @Bean
    LireHotesAutorisesGestionnaire lireHotesAutorisesGestionnaire(ListeHotesAutorisesRepository hotes, PorteeEchanges portee) {
        return new LireHotesAutorisesGestionnaire(hotes, portee);
    }

    @Bean
    ListerFournisseursConnectablesGestionnaire listerFournisseursConnectablesGestionnaire(FournisseursConnectables fournisseurs,
                                                                                          PorteeEchanges portee) {
        return new ListerFournisseursConnectablesGestionnaire(fournisseurs, portee);
    }

    @Bean
    ListerProtocolesGestionnaire listerProtocolesGestionnaire(ConnecteursDisponibles disponibles, PorteeEchanges portee) {
        return new ListerProtocolesGestionnaire(disponibles, portee);
    }

    @Bean
    ListerEchangesGestionnaire listerEchangesGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        return new ListerEchangesGestionnaire(lecture, portee);
    }

    @Bean
    ListerEnvoisBonsGestionnaire listerEnvoisBonsGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        return new ListerEnvoisBonsGestionnaire(lecture, portee);
    }

    @Bean
    ListerAvisGestionnaire listerAvisGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        return new ListerAvisGestionnaire(lecture, portee);
    }

    @Bean
    LireAvisGestionnaire lireAvisGestionnaire(AvisLivraisonRepository avis, RapprochementAvis rapprochement, PorteeEchanges portee) {
        return new LireAvisGestionnaire(avis, rapprochement, portee);
    }

    @Bean
    LireAvisCommandeGestionnaire lireAvisCommandeGestionnaire(AvisLivraisonRepository avis, RapprochementAvis rapprochement) {
        return new LireAvisCommandeGestionnaire(avis, rapprochement);
    }

    /** Port publié à l'approvisionnement : l'avis le plus récent d'une commande, proposé à la réception (VF-53). */
    @Bean
    AvisLivraisonPublies avisLivraisonPublies(LireAvisCommandeGestionnaire lecture) {
        return new AvisLivraisonPubliesAdaptateur(lecture);
    }
}

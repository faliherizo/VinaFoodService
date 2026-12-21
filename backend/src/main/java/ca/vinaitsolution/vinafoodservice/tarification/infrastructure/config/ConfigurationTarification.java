package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.AccepterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ConvenirPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.CreerContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RejeterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RemplacerParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ResumeQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireReferencesTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireResumeQuarantaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerContratsGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerLignesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerListesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.ContratRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.ListePrixRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.SerialisationChargementsAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ContratDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ErreurLignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.LignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ListePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixConvenuDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.SiteContratDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.proprietes.ProprietesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur.ReprisePrixAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur.ListesPrixConnecteurAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;


/** Assemblage du module tarification : gestionnaires (sans Spring) et regroupements de dépendances. */
@Configuration
public class ConfigurationTarification {

    @Bean
    VisibiliteTarification visibiliteTarification(ContratLecture contrats, Horloge horloge) {
        return new VisibiliteTarification(contrats, horloge);
    }

    @Bean
    ListePrixRepositoryAdaptateur.Depots depotsListePrix(ListePrixDepot listes, LignePrixDepot lignes, ErreurLignePrixDepot erreurs) {
        return new ListePrixRepositoryAdaptateur.Depots(listes, lignes, erreurs);
    }

    @Bean
    ContratRepositoryAdaptateur.Depots depotsContrat(ContratDepot contrats, SiteContratDepot sites, PrixConvenuDepot prixConvenus) {
        return new ContratRepositoryAdaptateur.Depots(contrats, sites, prixConvenus);
    }

    @Bean
    ChargerListePrixGestionnaire.Sources sourcesChargement(FichiersListePrix fichiers, ReferencesTarification references,
                                                          ArticlesTarification articles, PrixEnVigueur prix) {
        return new ChargerListePrixGestionnaire.Sources(fichiers, references, articles, prix);
    }

    @Bean
    ChargerListePrixGestionnaire.Ecriture ecritureChargement(ListePrixRepository listes, ParametresTarificationRepository parametres,
                                                             GenerateurIdentifiant generateur, Horloge horloge) {
        return new ChargerListePrixGestionnaire.Ecriture(listes, parametres, generateur, horloge);
    }

    @Bean
    ChargerListePrixGestionnaire chargerListePrixGestionnaire(PorteeTarification portee, ChargerListePrixGestionnaire.Sources sources,
                                                              ChargerListePrixGestionnaire.Ecriture ecriture,
                                                              SerialisationChargements serialisation) {
        return new ChargerListePrixGestionnaire(portee, sources, ecriture, serialisation);
    }

    /** Cible de la reprise des prix (VF-29, ADR 0136), publiée au module integration. */
    @Bean
    CibleReprise reprisePrix(ChargerListePrixGestionnaire.Sources sources, ChargerListePrixGestionnaire chargement, Horloge horloge) {
        return new ReprisePrixAdaptateur(sources, chargement, horloge);
    }

    /**
     * Cible des listes de prix reçues par API (VF-28, ADR 0157), publiée au module integration : son gestionnaire de chargement agit pour
     * tout le tenant (le connecteur n'a pas de portée d'utilisateur ; integration a déjà autorisé l'administrateur), avec les mêmes
     * sources, écritures et verrou que le chargement d'un fichier.
     */
    @Bean
    CibleListesPrix listesPrixParConnecteur(ChargerListePrixGestionnaire.Sources sources, ChargerListePrixGestionnaire.Ecriture ecriture,
                                            SerialisationChargements serialisation) {
        return new ListesPrixConnecteurAdaptateur(new ChargerListePrixGestionnaire(permission -> new PerimetreTarification.ToutLeTenant(),
                sources, ecriture, serialisation));
    }

    /**
     * Verrou consultatif (tenant, fournisseur) des chargements et des acceptations (VF-03c) ; attente bornée, 15 s par défaut.
     * Transaction dédiée en {@code READ COMMITTED} explicite : la lecture des prix en vigueur doit voir ce que le détenteur
     * précédent du verrou a validé.
     */
    @Bean
    SerialisationChargements serialisationChargements(PlatformTransactionManager transactions, VerrouTransactionnel verrou, PorteeLocataire portee,
                                                      ProprietesTarification proprietes) {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return new SerialisationChargementsAdaptateur(transaction, verrou, portee, proprietes.attenteMaximaleChargement());
    }

    @Bean
    AccepterLignePrixGestionnaire accepterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge,
                                                                SerialisationChargements serialisation) {
        return new AccepterLignePrixGestionnaire(listes, portee, horloge, serialisation);
    }

    @Bean
    RejeterLignePrixGestionnaire rejeterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        return new RejeterLignePrixGestionnaire(listes, portee, horloge);
    }

    @Bean
    RemplacerParametresTarificationGestionnaire remplacerParametresTarificationGestionnaire(ParametresTarificationRepository parametres,
                                                                                            PorteeTarification portee, Horloge horloge) {
        return new RemplacerParametresTarificationGestionnaire(parametres, portee, horloge);
    }

    @Bean
    CreerContratGestionnaire.Outils outilsCreationContrat(GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerContratGestionnaire.Outils(generateur, horloge);
    }

    @Bean
    CreerContratGestionnaire creerContratGestionnaire(ContratRepository contrats, ReferencesTarification references,
                                                      PorteeTarification portee, CreerContratGestionnaire.Outils outils) {
        return new CreerContratGestionnaire(contrats, references, portee, outils);
    }

    @Bean
    ConvenirPrixGestionnaire convenirPrixGestionnaire(ContratRepository contrats, ArticlesTarification articles,
                                                      PorteeTarification portee, Horloge horloge) {
        return new ConvenirPrixGestionnaire(contrats, articles, portee, horloge);
    }

    @Bean
    LireReferencesTarificationGestionnaire lireReferencesTarificationGestionnaire(ReferencesTarification references,
                                                                                  PorteeTarification portee,
                                                                              VisibiliteTarification visibilite) {
        return new LireReferencesTarificationGestionnaire(references, portee, visibilite);
    }

    @Bean
    LireParametresTarificationGestionnaire lireParametresTarificationGestionnaire(ParametresTarificationRepository parametres,
                                                                                  PorteeTarification portee) {
        return new LireParametresTarificationGestionnaire(parametres, portee);
    }

    @Bean
    LireResumeQuarantaineGestionnaire lireResumeQuarantaineGestionnaire(ResumeQuarantaine resume, PorteeTarification portee,
                                                                        VisibiliteTarification visibilite) {
        return new LireResumeQuarantaineGestionnaire(resume, portee, visibilite);
    }

    @Bean
    ListerListesPrixGestionnaire listerListesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee,
                                                              VisibiliteTarification visibilite) {
        return new ListerListesPrixGestionnaire(lecture, portee, visibilite);
    }

    @Bean
    LireListePrixGestionnaire lireListePrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee,
                                                        VisibiliteTarification visibilite) {
        return new LireListePrixGestionnaire(lecture, portee, visibilite);
    }

    @Bean
    ListerLignesPrixGestionnaire listerLignesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee,
                                                              VisibiliteTarification visibilite) {
        return new ListerLignesPrixGestionnaire(lecture, portee, visibilite);
    }

    @Bean
    ListerContratsGestionnaire listerContratsGestionnaire(ContratLecture lecture, PorteeTarification portee,
                                                          VisibiliteTarification visibilite, Horloge horloge) {
        return new ListerContratsGestionnaire(lecture, portee, visibilite, horloge);
    }

    @Bean
    LireContratGestionnaire lireContratGestionnaire(ContratLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite,
                                                    Horloge horloge) {
        return new LireContratGestionnaire(lecture, portee, visibilite, horloge);
    }
}

package ca.vinaitsolution.vinafoodservice.audit.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerConsultationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.AttesterIsolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ArchivePreuves;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ProduireDossierPreuvesGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ExporterJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.port.CalculEmpreinte;
import ca.vinaitsolution.vinafoodservice.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.LireVersionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.VerifierChaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.empreinte.adaptateur.EmpreinteSha256Adaptateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.TracerSaisieGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerSaisiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.service.AuteursSaisies;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur.InterceptionSaisiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur.TracesSaisiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.List;

@Configuration
public class ConfigurationAudit {

    @Bean
    ConsignerConsultationGestionnaire consignerConsultationGestionnaire(ConsultationSensibleRepository journal,
                                                                        GenerateurIdentifiant generateur,
                                                                        Horloge horloge, PublicateurEvenements publicateur) {
        return new ConsignerConsultationGestionnaire(journal, generateur, horloge, publicateur);
    }

    @Bean
    CalculEmpreinte calculEmpreinte() {
        return new EmpreinteSha256Adaptateur(EmpreinteSha256Adaptateur.SHA_256);
    }

    @Bean
    JournaliserModificationGestionnaire journaliserModificationGestionnaire(JournalConfigurationRepository journal, Horloge horloge,
                                                                            CalculEmpreinte calcul) {
        return new JournaliserModificationGestionnaire(journal, horloge, calcul);
    }

    @Bean
    ListerJournalGestionnaire listerJournalGestionnaire(JournalConfigurationLecture lecture) {
        return new ListerJournalGestionnaire(lecture);
    }

    @Bean
    LireVersionsGestionnaire lireVersionsGestionnaire(JournalConfigurationLecture lecture) {
        return new LireVersionsGestionnaire(lecture);
    }

    @Bean
    VerifierChaineGestionnaire verifierChaineGestionnaire(JournalConfigurationLecture lecture, CalculEmpreinte calcul) {
        return new VerifierChaineGestionnaire(lecture, calcul);
    }

    @Bean
    ExporterJournalGestionnaire exporterJournalGestionnaire(JournalConfigurationLecture lecture, VerifierChaineGestionnaire verification,
                                                            List<FormatJournal> formats) {
        return new ExporterJournalGestionnaire(lecture, verification, formats);
    }

    @Bean
    TracerSaisieGestionnaire tracerSaisieGestionnaire(TracesSaisiesRepository traces) {
        return new TracerSaisieGestionnaire(traces);
    }

    @Bean
    ListerSaisiesGestionnaire listerSaisiesGestionnaire(TracesSaisiesLecture lecture, PorteeUtilisateur portee, AnnuaireAuteurs annuaire,
                                                        RolesActeurs roles) {
        return new ListerSaisiesGestionnaire(lecture, portee, new AuteursSaisies(annuaire, roles));
    }

    @Bean
    TracesSaisiesAdaptateur.Outils outilsTracesSaisies(JsonMapper json, AuditPersistanceMappeur mappeur, Clock horloge) {
        return new TracesSaisiesAdaptateur.Outils(json, mappeur, horloge);
    }

    @Bean
    InterceptionSaisiesAdaptateur.Outils outilsInterceptionSaisies(JsonMapper json, GenerateurIdentifiant identifiants, Horloge horloge) {
        return new InterceptionSaisiesAdaptateur.Outils(json, identifiants, horloge);
    }

    @Bean
    ListerConsultationsGestionnaire listerConsultationsGestionnaire(ConsultationLecture lecture) {
        return new ListerConsultationsGestionnaire(lecture);
    }

    @Bean
    AttesterIsolementGestionnaire attesterIsolementGestionnaire(InspectionIsolement inspection, Horloge horloge) {
        return new AttesterIsolementGestionnaire(inspection, horloge);
    }

    @Bean
    ProduireDossierPreuvesGestionnaire produireDossierPreuvesGestionnaire(ExporterJournalGestionnaire journal, ConsultationLecture consultations,
                                                                          AttesterIsolementGestionnaire isolement, ArchivePreuves archive) {
        return new ProduireDossierPreuvesGestionnaire(journal, consultations, isolement, archive);
    }
}

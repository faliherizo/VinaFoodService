package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirFournisseurIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.FournisseurIdentiteLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OrganisationLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireFournisseurIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireOrganisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerOrganisationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.FournisseurIdentiteValidator;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueAdresseFournisseur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ApprouverDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DemanderDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.empreinte.adaptateur.EmpreinteAttestationAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesFournisseurs;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesSauvegardes;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.InscrireLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReactiverLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.SuspendreLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerLocatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.AttribuerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CreerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ModifierOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireAbonnementGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerModulesConnusGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerOffresGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.OffreValidator;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CalculerPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CreerTaxeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirTarifOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ModifierTaxeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ValiderPrefactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ExportPrefactures;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ExporterPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerTaxesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.TarifValidator;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.TaxeValidator;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ConfigurationLocataire {

    @Bean
    InscrireLocataireGestionnaire inscrireLocataireGestionnaire(LocataireRepository locataires, GenerateurIdentifiant generateur,
                                                                TransactionPlateforme transaction, PublicateurEvenements publicateur) {
        return new InscrireLocataireGestionnaire(locataires, generateur,
                new InscrireLocataireGestionnaire.Services(transaction, publicateur));
    }

    @Bean
    SuspendreLocataireGestionnaire suspendreLocataireGestionnaire(LocataireRepository locataires) {
        return new SuspendreLocataireGestionnaire(locataires);
    }

    @Bean
    ReactiverLocataireGestionnaire reactiverLocataireGestionnaire(LocataireRepository locataires, DestructionRepository destructions) {
        return new ReactiverLocataireGestionnaire(locataires, destructions);
    }

    @Bean
    DefinirModulesLocataireGestionnaire definirModulesLocataireGestionnaire(ModulesConnus connus, ModulesLocataireRepository modules,
                                                                            OffreRepository offres) {
        return new DefinirModulesLocataireGestionnaire(connus, modules, offres);
    }

    @Bean
    OffreValidator offreValidator(ModulesConnus connus) {
        return new OffreValidator(connus);
    }

    @Bean
    CreerOffreGestionnaire creerOffreGestionnaire(OffreValidator validator, OffreRepository offres, GenerateurIdentifiant generateur) {
        return new CreerOffreGestionnaire(validator, offres, generateur);
    }

    @Bean
    ModifierOffreGestionnaire modifierOffreGestionnaire(OffreValidator validator, OffreRepository offres) {
        return new ModifierOffreGestionnaire(validator, offres);
    }

    @Bean
    AttribuerOffreGestionnaire attribuerOffreGestionnaire(ModulesConnus connus, OffreRepository offres, ModulesLocataireRepository modules,
                                                          LicencesActives licences) {
        return new AttribuerOffreGestionnaire(connus, offres, modules, licences);
    }

    @Bean
    DefinirTarifOffreGestionnaire definirTarifOffreGestionnaire(OffreRepository offres) {
        return new DefinirTarifOffreGestionnaire(new TarifValidator(), offres);
    }

    @Bean
    CreerTaxeGestionnaire creerTaxeGestionnaire(TaxeRepository taxes, GenerateurIdentifiant generateur) {
        return new CreerTaxeGestionnaire(new TaxeValidator(), taxes, generateur);
    }

    @Bean
    ModifierTaxeGestionnaire modifierTaxeGestionnaire(TaxeRepository taxes) {
        return new ModifierTaxeGestionnaire(new TaxeValidator(), taxes);
    }

    @Bean
    CalculerPrefacturesGestionnaire calculerPrefacturesGestionnaire(LocataireLecture locataires, ModulesLocataireRepository modules,
                                                                    OffreRepository offres, Facturation facturation) {
        return new CalculerPrefacturesGestionnaire(new CalculerPrefacturesGestionnaire.Sources(locataires, modules, offres,
                facturation.licences()), facturation.taxes(), facturation.prefactures(), facturation.generateur());
    }

    @Bean
    Facturation facturation(LicencesActives licences, TaxeLecture taxes, PrefactureRepository prefactures, GenerateurIdentifiant generateur) {
        return new Facturation(licences, taxes, prefactures, generateur);
    }

    @Bean
    ValiderPrefactureGestionnaire validerPrefactureGestionnaire(PrefactureRepository prefactures, Horloge horloge) {
        return new ValiderPrefactureGestionnaire(prefactures, horloge);
    }

    @Bean
    ListerTaxesGestionnaire listerTaxesGestionnaire(TaxeLecture lecture) {
        return new ListerTaxesGestionnaire(lecture);
    }

    @Bean
    ListerPrefacturesGestionnaire listerPrefacturesGestionnaire(PrefactureLecture lecture) {
        return new ListerPrefacturesGestionnaire(lecture);
    }

    @Bean
    ExporterPrefacturesGestionnaire exporterPrefacturesGestionnaire(PrefactureLecture lecture, List<ExportPrefactures> formats) {
        return new ExporterPrefacturesGestionnaire(lecture, formats);
    }

    /** Dépendances du calcul des préfactures, regroupées (une méthode de fabrique reçoit au plus quatre paramètres). */
    record Facturation(LicencesActives licences, TaxeLecture taxes, PrefactureRepository prefactures, GenerateurIdentifiant generateur) {
    }

    @Bean
    ListerModulesConnusGestionnaire listerModulesConnusGestionnaire(ModulesConnus connus) {
        return new ListerModulesConnusGestionnaire(connus);
    }

    @Bean
    ListerOffresGestionnaire listerOffresGestionnaire(OffreLecture lecture) {
        return new ListerOffresGestionnaire(lecture);
    }

    @Bean
    LireAbonnementGestionnaire lireAbonnementGestionnaire(ModulesLocataireLecture registre, OffreLecture offres, LicencesActives licences) {
        return new LireAbonnementGestionnaire(registre, offres, licences);
    }

    @Bean
    LireModulesLocataireGestionnaire lireModulesLocataireGestionnaire(ModulesConnus connus, ModulesLocataireLecture lecture) {
        return new LireModulesLocataireGestionnaire(connus, lecture);
    }

    @Bean
    ListerLocatairesGestionnaire listerLocatairesGestionnaire(LocataireLecture lecture) {
        return new ListerLocatairesGestionnaire(lecture);
    }

    @Bean
    LireLocataireGestionnaire lireLocataireGestionnaire(LocataireLecture lecture) {
        return new LireLocataireGestionnaire(lecture);
    }

    @Bean
    DemanderDestructionGestionnaire demanderDestructionGestionnaire(LocataireRepository locataires, DestructionRepository destructions,
                                                                    Horloge horloge) {
        return new DemanderDestructionGestionnaire(locataires, destructions, horloge);
    }

    @Bean
    ApprouverDestructionGestionnaire.Services servicesDestruction(TransactionPlateforme transaction, Horloge horloge,
                                                                  ProprietesSauvegardes sauvegardes, PublicateurEvenements publicateur) {
        return new ApprouverDestructionGestionnaire.Services(transaction, horloge, new EmpreinteAttestationAdaptateur(
                EmpreinteAttestationAdaptateur.SHA_256), sauvegardes.retention(), publicateur);
    }

    @Bean
    ApprouverDestructionGestionnaire approuverDestructionGestionnaire(DestructionRepository destructions, EffacementTenant effacement,
                                                                      ApprouverDestructionGestionnaire.Services services) {
        return new ApprouverDestructionGestionnaire(destructions, effacement, services);
    }

    @Bean
    LireDestructionGestionnaire lireDestructionGestionnaire(DestructionRepository destructions) {
        return new LireDestructionGestionnaire(destructions);
    }

    @Bean
    DefinirFournisseurIdentiteGestionnaire definirFournisseurIdentiteGestionnaire(FournisseurIdentiteRepository fournisseurs,
                                                                                  ProprietesFournisseurs proprietes) {
        return new DefinirFournisseurIdentiteGestionnaire(new FournisseurIdentiteValidator(
                new PolitiqueAdresseFournisseur(proprietes.reseauInterneAdmis())), fournisseurs);
    }

    @Bean
    LireFournisseurIdentiteGestionnaire lireFournisseurIdentiteGestionnaire(FournisseurIdentiteLecture lecture) {
        return new LireFournisseurIdentiteGestionnaire(lecture);
    }

    @Bean
    ListerOrganisationsGestionnaire listerOrganisationsGestionnaire(OrganisationLecture lecture) {
        return new ListerOrganisationsGestionnaire(lecture);
    }

    @Bean
    LireOrganisationGestionnaire lireOrganisationGestionnaire(OrganisationLecture lecture) {
        return new LireOrganisationGestionnaire(lecture);
    }
}

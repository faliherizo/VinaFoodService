package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterBudgetComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterFactureComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterPaiementComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReviserBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirFactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.EnvoisComptablesEcouteur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.integration.adaptateur.CibleComptableFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleComptable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/**
 * Assemblage des imports comptables de la finance (VF-27 ; ADR 0162) : les gestionnaires de saisie y agissent pour tout le tenant (le
 * compte de service du connecteur n'a pas de portée d'utilisateur ; integration a déjà autorisé l'administrateur qui charge à la demande).
 * Ces instances ne sont pas des beans : les écrans gardent les gestionnaires bornés à la portée de la personne.
 */
@Configuration
public class ConfigurationComptabilite {

    /** Portée du compte de service : tout le tenant, pour toute permission. */
    static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();

    /** Commandes et fournisseurs lus dans l'approvisionnement et l'organisation, et unité de travail. */
    record AchatsComptables(CommandesFacturation commandes, FournisseursFacturation fournisseurs, UniteDeTravailFinance unite) {
    }

    @Bean
    AchatsComptables achatsComptables(CommandesFacturation commandes, FournisseursFacturation fournisseurs, UniteDeTravailFinance unite) {
        return new AchatsComptables(commandes, fournisseurs, unite);
    }

    /** Commandes envoyées lues par la boîte d'envoi comptable (VF-27). */
    @Bean
    EnvoisComptablesEcouteur.Achats achatsEnvoisComptables(AchatsFinance valeurs, CommandesFacturation commandes) {
        return new EnvoisComptablesEcouteur.Achats(valeurs, commandes);
    }

    /** Date de la pièce et devise de tenue de l'engagement envoyé (ADR 0209). */
    @Bean
    EnvoisComptablesEcouteur.Contexte contexteEnvoisComptables(Horloge horloge, DeviseTenuePubliee tenue) {
        return new EnvoisComptablesEcouteur.Contexte(horloge, tenue);
    }

    @Bean
    ImporterBudgetComptableGestionnaire.Lectures lecturesImportBudgets(BudgetsLecture budgets, BudgetRepository registre,
                                                                       PrestatairesFinance prestataires) {
        return new ImporterBudgetComptableGestionnaire.Lectures(budgets, registre, prestataires);
    }

    @Bean
    ImporterBudgetComptableGestionnaire.Actions actionsImportBudgets(BudgetRepository budgets, SitesBudgets sources,
                                                                     BudgetsLecture lecture, ConfigurationBudgets.ServicesBudgets services) {
        PorteeBudgets portee = new PorteeBudgets(TOUT_LE_TENANT, PartBudget.SiteEntier::new);
        return new ImporterBudgetComptableGestionnaire.Actions(new SaisirBudgetGestionnaire(budgets, new SaisirBudgetGestionnaire.Sources(
                sources.sites(), sources.prestataires(), lecture), new SaisirBudgetGestionnaire.Services(portee, services.horloge(), services.identifiants(),
                services.tenue())),
                new ReviserBudgetGestionnaire(new AccesBudgets(budgets, portee), services.horloge()));
    }

    @Bean
    ImporterBudgetComptableGestionnaire importerBudgetComptableGestionnaire(ImporterBudgetComptableGestionnaire.Lectures lectures,
                                                                            ImporterBudgetComptableGestionnaire.Actions actions,
                                                                            Horloge horloge) {
        return new ImporterBudgetComptableGestionnaire(lectures, actions, horloge);
    }

    @Bean
    ImporterFactureComptableGestionnaire importerFactureComptableGestionnaire(FactureRepository factures, AchatsComptables achats,
                                                                              TauxEnVigueur taux,
                                                                              SaisirFactureGestionnaire.Services communs) {
        SaisirFactureGestionnaire saisir = new SaisirFactureGestionnaire(factures, new SaisirFactureGestionnaire.Sources(achats.commandes(),
                achats.fournisseurs(), taux), new SaisirFactureGestionnaire.Services(new PorteeControle(TOUT_LE_TENANT), communs.horloge(),
                communs.identifiants(), communs.evenements()));
        return new ImporterFactureComptableGestionnaire(saisir, achats.commandes(), achats.unite());
    }

    @Bean
    ImporterPaiementComptableGestionnaire.Services servicesImportPaiements(Horloge horloge, GenerateurIdentifiant identifiants,
                                                                          UniteDeTravailFinance unite) {
        return new ImporterPaiementComptableGestionnaire.Services(horloge, identifiants, unite);
    }

    @Bean
    ImporterPaiementComptableGestionnaire importerPaiementComptableGestionnaire(FactureRepository factures, JournalRepository journal,
                                                                                ImporterPaiementComptableGestionnaire.Services services) {
        return new ImporterPaiementComptableGestionnaire(factures, journal, services);
    }

    /** Port publié par integration (VF-27) : la cible des budgets, factures et paiements reçus du système comptable. */
    @Bean
    CibleComptable cibleComptable(ImporterBudgetComptableGestionnaire budgets, ImporterFactureComptableGestionnaire factures,
                                  ImporterPaiementComptableGestionnaire paiements, UniteDeTravailFinance unite) {
        return new CibleComptableFinanceAdaptateur(new CibleComptableFinanceAdaptateur.Importations(budgets, factures, paiements), unite);
    }
}

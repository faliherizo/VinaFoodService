package ca.vinaitsolution.vinafoodservice.audit;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Règles exécutables du journal de configuration (MT-05, règle 6 ; ADR 0013) : la liste des commandes journalisées est fermée
 * et aucune commande ne porte sur un résident ni n'appartient au service de traiteur (EF-57) : aucun renseignement personnel d'un
 * résident n'entre dans le journal, qui est lisible par l'administration du tenant.
 */
@Tag("architecture")
class JournalConfigurationArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("ca.vinaitsolution.vinafoodservice");

    private static final Set<String> GESTIONNAIRES = Set.of(
            "AccepterInvitationGestionnaire", "ActiverTypeIdentifiantGestionnaire", "AffecterPartenaireGestionnaire",
            "AjouterCorrespondanceGestionnaire", "CreerPartenaireGestionnaire", "TerminerAffectationGestionnaire",
            "AjouterPlageGestionnaire", "AppliquerGabaritGestionnaire", "AppliquerLotGestionnaire", "ValiderLotGestionnaire",
            "ReglerConnecteurGestionnaire", "DefinirHotesAutorisesGestionnaire", "ReglerConnecteurComptableGestionnaire",
            "RemplacerProfilODataGestionnaire",
            "DefinirCorrespondanceComptableGestionnaire", "RetirerCorrespondanceComptableGestionnaire",
            "AttribuerRoleGestionnaire", "ChangerEtatUtilisateurGestionnaire",
            "CloreEvenementGestionnaire", "CompleterRubriquesGestionnaire", "ConfigurerAnnuaireGestionnaire",
            "CreerCatalogueGestionnaire", "CreerCorrespondanceGestionnaire", "CreerFormulaireGestionnaire",
            "CreerInstallationGestionnaire", "CreerRegionGestionnaire", "CreerRoleGestionnaire", "CreerTypeIdentifiantGestionnaire",
            "OuvrirLieuStockageGestionnaire", "ReglerCanalGestionnaire", "CreerValeurCatalogueGestionnaire", "DefinirComplementAideGestionnaire",
            "DefinirDestinatairesGestionnaire", "DefinirDureesGestionnaire",
            "DefinirParametresConnexionLocaleGestionnaire", "DefinirParametresSessionGestionnaire",
            "RemplacerSeuilsGestionnaire", "DefinirTableauDeBordGestionnaire", "CreerProfilCompositionGestionnaire",
            "ModifierProfilCompositionGestionnaire", "RetirerProfilCompositionGestionnaire", "DesactiverTypeIdentifiantGestionnaire",
            "DesignerCatalogueGestionnaire", "DesignerCatalogueTypesGestionnaire", "DetacherIdentiteGestionnaire",
            "ExporterJournalGestionnaire", "FermerInstallationGestionnaire", "InscrireUtilisateurGestionnaire",
            "InviterUtilisateurGestionnaire", "ModifierCatalogueGestionnaire", "ModifierInstallationGestionnaire",
            "ModifierValeurCatalogueGestionnaire",
            "DefinirOrganisationUtilisateurGestionnaire", "RetirerOrganisationUtilisateurGestionnaire",
            "OuvrirCompteLocalGestionnaire", "PublierFormulaireGestionnaire", "RattacherIdentiteGestionnaire",
            "ReactiverValeurCatalogueGestionnaire", "RedigerFormulaireGestionnaire", "RemplacerCorrespondanceGestionnaire",
            "RetirerAttributionGestionnaire", "RetirerComplementAideGestionnaire", "RetirerCorrespondanceGestionnaire",
            "RemplacerParametresPrevisionGestionnaire", "RemplacerParametresTarificationGestionnaire",
            "RemplacerParametresProductionGestionnaire", "RemplacerParametresSynchronisationGestionnaire", "CreerContratGestionnaire",
            "ConvenirPrixGestionnaire", "RetirerPlageGestionnaire", "RetirerValeurCatalogueGestionnaire",
            "SuspendreValeurCatalogueGestionnaire", "CreerDenreeGestionnaire", "ModifierDenreeGestionnaire",
            "DefinirValeursNutritivesGestionnaire", "DefinirConversionsGestionnaire", "AjouterArticleGestionnaire",
            "RetirerArticleGestionnaire", "RetirerDenreeGestionnaire", "CreerRecetteGestionnaire",
            "ModifierFicheRecetteGestionnaire", "OuvrirVersionGestionnaire", "ModifierBrouillonGestionnaire",
            "ActiverBrouillonGestionnaire", "EmettreJetonScimGestionnaire", "RevoquerJetonScimGestionnaire",
            "ProvisionnerUtilisateurGestionnaire", "ModifierUtilisateurProvisionneGestionnaire",
            "RetirerUtilisateurProvisionneGestionnaire", "ProvisionnerGroupeGestionnaire", "ModifierGroupeProvisionneGestionnaire",
            "RetirerGroupeProvisionneGestionnaire", "LierRolesGroupeGestionnaire", "DefinirProtectionAdministrationGestionnaire",
            "RemplacerBornesGestionnaire", "AjouterPhotoGestionnaire", "ModifierTextePhotoGestionnaire", "RetirerPhotoGestionnaire",
            "DefinirRegleGestionnaire", "ClasserMetsGestionnaire", "DesignerUniteMasseGestionnaire",
            "RemplacerParametresInventaireGestionnaire", "RemplacerParametresPopulariteGestionnaire", "RemplacerParametresCoutGestionnaire",
            "RemplacerParametresFinanceGestionnaire", "AjouterTauxChangeGestionnaire",
            "RemplacerParametresControleGestionnaire", "RemplacerParametresBudgetGestionnaire",
            "RemplacerParametresQuantitesGestionnaire", "RemplacerParametresAlertesGestionnaire", "RemplacerParametresAnomaliesGestionnaire",
            "RemplacerAbonnementsRoleGestionnaire", "FixerPlafondCourrielsGestionnaire");

    private static final List<String> MODULES_SANS_JOURNAL = List.of(".traiteur.");

    private static List<JavaMethod> annotees() {
        return CLASSES.stream().flatMap(classe -> classe.getMethods().stream())
                .filter(methode -> methode.isAnnotatedWith(ModificationConfiguration.class)).toList();
    }

    @Test
    void doitJournaliserExactementLesCommandesDeConfigurationListees() {
        // Act
        Set<String> classes = Set.copyOf(annotees().stream().map(methode -> methode.getOwner().getSimpleName()).toList());

        // Assert
        assertThat(classes).isEqualTo(GESTIONNAIRES);
    }

    @Test
    void doitExclureLesCommandesPortantSurUnResident() {
        // Act
        List<String> fautives = annotees().stream().map(methode -> methode.getOwner().getName())
                .filter(nom -> MODULES_SANS_JOURNAL.stream().anyMatch(nom::contains) || nom.contains("Resident")).toList();

        // Assert
        assertThat(fautives).isEmpty();
    }
}

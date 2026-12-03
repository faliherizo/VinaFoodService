package ca.vinaitsolution.vinafoodservice.audit;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Règles exécutables du journal de configuration (MT-05, règle 6 ; ADR 0013) : la liste des commandes journalisées est fermée
 * (annexe A de la fiche) et aucune commande d'un module clinique n'est annotée (aucun renseignement de santé dans le journal).
 */
class JournalConfigurationArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("ca.vinaitsolution.vinafoodservice");

    private static final Set<String> GESTIONNAIRES = Set.of("CreerTypeIdentifiantGestionnaire", "ActiverTypeIdentifiantGestionnaire",
            "DesactiverTypeIdentifiantGestionnaire", "CreerCatalogueGestionnaire", "CreerValeurCatalogueGestionnaire",
            "ModifierValeurCatalogueGestionnaire", "RetirerValeurCatalogueGestionnaire", "CreerCorrespondanceGestionnaire",
            "ModifierCatalogueGestionnaire", "SuspendreValeurCatalogueGestionnaire", "ReactiverValeurCatalogueGestionnaire",
            "RemplacerCorrespondanceGestionnaire", "CreerInstallationGestionnaire", "FermerInstallationGestionnaire",
            "CreerUniteGestionnaire", "DesignerCatalogueTypesGestionnaire", "CreerRoleGestionnaire", "InscrireUtilisateurGestionnaire",
            "ChangerEtatUtilisateurGestionnaire", "AttribuerRoleGestionnaire", "DefinirParametresSessionGestionnaire", "RattacherIdentiteGestionnaire",
            "DetacherIdentiteGestionnaire", "InviterUtilisateurGestionnaire", "AccepterInvitationGestionnaire", "RetirerAttributionGestionnaire",
            "CreerConnecteurGestionnaire", "ChangerEtatConnecteurGestionnaire", "DesignerParametresLaboratoireGestionnaire", "DesignerCatalogueGestionnaire", "ExporterJournalGestionnaire",
            "DefinirTableauDeBordGestionnaire", "DefinirComplementAideGestionnaire", "RetirerComplementAideGestionnaire", "CreerFormulaireGestionnaire", "RedigerFormulaireGestionnaire", "PublierFormulaireGestionnaire",
            "DefinirDestinatairesGestionnaire", "DefinirDureesGestionnaire", "CompleterRubriquesGestionnaire", "CloreEvenementGestionnaire",
            "DefinirSeuilsGestionnaire", "OuvrirCompteLocalGestionnaire", "DefinirParametresConnexionLocaleGestionnaire",
            "CreerAntimicrobienGestionnaire", "ModifierAntimicrobienGestionnaire", "DefinirDddGestionnaire",
            "PlacerSousSurveillanceGestionnaire", "RetirerDeLaSurveillanceGestionnaire", "DesignerParametresPharmacieGestionnaire",
            "CreerRegleGestionnaire", "RedigerVersionGestionnaire", "ApprouverVersionGestionnaire", "RefuserVersionGestionnaire",
            // VM-06 (ADR 0045) : annuaire de l'organisme, correspondances groupe → rôle, plages réseau internes.
            "ConfigurerAnnuaireGestionnaire", "AjouterCorrespondanceGestionnaire", "RetirerCorrespondanceGestionnaire",
            "AjouterPlageGestionnaire", "RetirerPlageGestionnaire",
            "DefinirParametresCumulGestionnaire", "DefinirConversionUniteGestionnaire",
            // VM-01-R (ADR 0057) : reprises motivées du référentiel des antimicrobiens.
            "AnnulerDddGestionnaire", "CorrigerDddGestionnaire", "AnnulerRetraitGestionnaire",
            // VM-13c (ADR 0060) : stratégie de dépôt des notes au dossier de l'usager.
            "DefinirDepotNotesGestionnaire",
            // VM-13d (ADR 0061) : qui scelle les notes du tenant.
            "DefinirSignatureNotesGestionnaire");

    private static final List<String> MODULES_CLINIQUES = List.of(".patient.", ".parcours.");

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
    void doitExclureLesModulesCliniquesEtLesCommandesSurUnPatient() {
        // Act
        List<String> fautives = annotees().stream().map(methode -> methode.getOwner().getName())
                .filter(nom -> MODULES_CLINIQUES.stream().anyMatch(nom::contains) || nom.contains("Patient") || nom.contains("Cas")
                        && !nom.contains("Catalogue")).toList();

        // Assert
        assertThat(fautives).isEmpty();
    }
}

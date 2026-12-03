package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.AttribuerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande.ContenuOffre;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirModulesLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ModifierOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.AttribuerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CreerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ModifierOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireAbonnementRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerOffresRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireAbonnementGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerOffresGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.OffreValidator;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.AbonnementVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TarifVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreEnUsage;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PlafondLicencesDepasse;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.ModulesLocataireMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffresMemoire;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Catalogue des offres, attribution à un tenant et accès borné par l'offre (MT-10 b, CA-1 à CA-3, CA-5). */
class CommandesOffresTest {

    private static final CodeModule SURVEILLANCE = new CodeModule("surveillance");
    private static final CodeModule ALERTE = new CodeModule("alerte");
    private static final CodeModule ECLOSION = new CodeModule("eclosion");
    private static final CodeModule IDENTITE = new CodeModule("identite");
    private static final ModulesConnus CONNUS = () -> new PolitiqueActivationModules(Set.of(SURVEILLANCE, ALERTE, ECLOSION, IDENTITE),
            Set.of(IDENTITE), Map.of(ALERTE, Set.of(SURVEILLANCE), ECLOSION, Set.of(SURVEILLANCE)));
    private static final ContenuOffre ESSENTIELLE = new ContenuOffre("Offre essentielle", List.of("surveillance"), List.of(" alerte "), 10, 15);

    private final ModulesLocataireMemoire registre = new ModulesLocataireMemoire();
    private final OffresMemoire offres = new OffresMemoire(registre);
    private final OffreValidator validator = new OffreValidator(CONNUS);
    private final CreerOffreGestionnaire creation = new CreerOffreGestionnaire(validator, offres, UUID::randomUUID);
    private final ModifierOffreGestionnaire modification = new ModifierOffreGestionnaire(validator, offres);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private long licencesActives;
    private final AttribuerOffreGestionnaire attribution = new AttribuerOffreGestionnaire(CONNUS, offres, registre,
            tenant -> licencesActives);
    private final DefinirModulesLocataireGestionnaire definition = new DefinirModulesLocataireGestionnaire(CONNUS, registre, offres);

    @Test
    void doitCreerUneOffreEtLaLister() {
        // Act
        OffreId id = creation.traiter(new CreerOffreCommande("essentielle", ESSENTIELLE));

        // Assert
        assertThat(new ListerOffresGestionnaire(offres).traiter(new ListerOffresRequete())).containsExactly(new OffreVue(id.valeur(),
                "essentielle", "Offre essentielle", List.of("surveillance"), List.of("alerte"), 10, Optional.of(15),
                new TarifVue(new BigDecimal("0.00"), new BigDecimal("0.00"), Map.of())));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDeLOffreEnUnePasse() {
        // Arrange
        CreerOffreCommande commande = new CreerOffreCommande("E", new ContenuOffre("", List.of("Alerte"), null, null, null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactlyInAnyOrder(new ErreurChamp("code", "locataire.offre.code-invalide"),
                        new ErreurChamp("nom", "locataire.offre.nom-invalide"),
                        new ErreurChamp("licencesIncluses", "locataire.offre.licences-invalides"),
                        new ErreurChamp("modulesInclus", "locataire.module-inconnu"));
    }

    @Test
    void doitRapporterLesCodesMalFormesDesDeuxListesEtUnModuleNul() {
        // Arrange
        ContenuOffre contenu = new ContenuOffre("Offre", Arrays.asList((String) null), List.of("A"), 1, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(new CreerOffreCommande("offre", contenu)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactlyInAnyOrder(
                        new ErreurChamp("modulesInclus", "locataire.module-inconnu"),
                        new ErreurChamp("modulesOptionnels", "locataire.module-inconnu"));
    }

    @Test
    void doitRefuserUneCompositionDontUneDependanceManque() {
        // Arrange
        ContenuOffre contenu = new ContenuOffre("Offre alertes", List.of("alerte"), List.of(), 5, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(new CreerOffreCommande("alertes", contenu)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("modulesInclus", "locataire.offre.dependance-hors-offre")));
    }

    @Test
    void doitRecomposerUneOffreNonAttribuee() {
        // Arrange
        OffreId id = creation.traiter(new CreerOffreCommande("essentielle", ESSENTIELLE));
        ContenuOffre elargie = new ContenuOffre("Offre élargie", List.of("surveillance", "eclosion"), List.of(), 20, null);

        // Act
        modification.traiter(new ModifierOffreCommande(id, elargie));

        // Assert
        assertThat(offres.toutes()).extracting(OffreVue::modulesInclus).containsExactly(List.of("eclosion", "surveillance"));
    }

    @Test
    void doitRefuserDeRecomposerUneOffreAttribuee() {
        // Arrange
        OffreId id = attribuerEssentielle();
        ModifierOffreCommande commande = new ModifierOffreCommande(id, new ContenuOffre("Offre", List.of("surveillance"), List.of(), 10, 15));

        // Act & Assert
        assertThatExceptionOfType(OffreEnUsage.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRefuserDeModifierUneOffreInconnue() {
        // Arrange
        ModifierOffreCommande commande = new ModifierOffreCommande(new OffreId(UUID.randomUUID()), ESSENTIELLE);

        // Act & Assert
        assertThatExceptionOfType(OffreIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitDesactiverALAttributionLesModulesHorsSocleEtHorsInclus() {
        // Act
        OffreId id = attribuerEssentielle();

        // Assert
        assertThat(registre.charger(locataire)).contains(new ModulesLocataire(locataire, Set.of(ALERTE, ECLOSION), Optional.of(id)));
    }

    @Test
    void doitRefuserLAttributionQuandLesLicencesActivesDepassentLePlafond() {
        // Arrange
        registre.inscrire(locataire);
        OffreId id = creation.traiter(new CreerOffreCommande("essentielle", ESSENTIELLE));
        licencesActives = 16;
        AttribuerOffreCommande commande = new AttribuerOffreCommande(locataire, id.valeur());

        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesDepasse.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitRefuserUneAttributionSansOffre() {
        // Arrange
        AttribuerOffreCommande commande = new AttribuerOffreCommande(locataire, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> attribution.traiter(commande))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("offre", "locataire.offre.obligatoire")));
    }

    @Test
    void doitRefuserUneOffreInconnue() {
        // Arrange
        registre.inscrire(locataire);
        AttribuerOffreCommande commande = new AttribuerOffreCommande(locataire, UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(OffreIntrouvable.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitRefuserDAttribuerUneOffreAUnTenantInconnu() {
        // Arrange
        OffreId id = creation.traiter(new CreerOffreCommande("essentielle", ESSENTIELLE));
        AttribuerOffreCommande commande = new AttribuerOffreCommande(locataire, id.valeur());

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitActiverUnModuleOptionnelDeLOffre() {
        // Arrange
        attribuerEssentielle();

        // Act
        definition.traiter(new DefinirModulesLocataireCommande(locataire, List.of("eclosion")));

        // Assert
        assertThat(registre.charger(locataire)).get().extracting(ModulesLocataire::inactifs).isEqualTo(Set.of(ECLOSION));
    }

    @Test
    void doitRefuserDActiverUnModuleHorsOffre() {
        // Arrange
        attribuerEssentielle();
        DefinirModulesLocataireCommande commande = new DefinirModulesLocataireCommande(locataire, List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("inactifs", "locataire.module-hors-offre")));
    }

    @Test
    void doitLireLOffreEtLesLicencesActivesDuTenant() {
        // Arrange
        attribuerEssentielle();
        licencesActives = 7;

        // Act
        Optional<AbonnementVue> abonnement = lireAbonnement(locataire);

        // Assert
        assertThat(abonnement).get().satisfies(vue -> {
            assertThat(vue.offre()).get().extracting(OffreVue::code).isEqualTo("essentielle");
            assertThat(vue.licencesActives()).isEqualTo(7);
        });
    }

    @Test
    void doitNeRienLirePourUnTenantInconnu() {
        // Act
        Optional<AbonnementVue> abonnement = lireAbonnement(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(abonnement).isEmpty();
    }

    private Optional<AbonnementVue> lireAbonnement(LocataireId tenant) {
        return new LireAbonnementGestionnaire(registre, offres, cible -> licencesActives).traiter(new LireAbonnementRequete(tenant));
    }

    private OffreId attribuerEssentielle() {
        registre.inscrire(locataire);
        OffreId id = creation.traiter(new CreerOffreCommande("essentielle", ESSENTIELLE));
        attribution.traiter(new AttribuerOffreCommande(locataire, id.valeur()));
        return id;
    }
}

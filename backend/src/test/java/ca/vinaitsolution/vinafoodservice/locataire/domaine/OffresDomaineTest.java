package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreEnUsage;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.QuotaLicences;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Offres (MT-10 b) : code, nom, licences, composition, modification d'une offre attribuée, accès borné par l'offre. */
class OffresDomaineTest {

    private static final CodeModule SURVEILLANCE = new CodeModule("surveillance");
    private static final CodeModule ALERTE = new CodeModule("alerte");
    private static final CodeModule ECLOSION = new CodeModule("eclosion");
    private static final CodeModule IDENTITE = new CodeModule("identite");
    private static final PolitiqueActivationModules POLITIQUE = new PolitiqueActivationModules(
            Set.of(SURVEILLANCE, ALERTE, ECLOSION, IDENTITE), Set.of(IDENTITE),
            Map.of(ALERTE, Set.of(SURVEILLANCE), ECLOSION, Set.of(SURVEILLANCE)));
    private static final CompositionOffre ESSENTIELLE = new CompositionOffre(Set.of(SURVEILLANCE), Set.of(ALERTE));
    private static final QuotaLicences DIX = new QuotaLicences(10, Optional.empty());

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Essentielle", "e", "-essentielle", "essentielle_2027"})
    void doitRefuserUnCodeDOffreMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeOffre(code)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("code", "locataire.offre.code-invalide")));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" x ", ""})
    void doitRefuserUnNomDOffreTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomOffre(nom)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("nom", "locataire.offre.nom-invalide")));
    }

    @Test
    void doitRefuserUnNomDOffreTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomOffre("n".repeat(151)));
    }

    @Test
    void doitNettoyerUnNomDOffreValide() {
        // Act
        NomOffre nom = new NomOffre("  Offre essentielle ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Offre essentielle");
    }

    @Test
    void doitRefuserDesLicencesNegatives() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new QuotaLicences(-1, Optional.empty()))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("licencesIncluses", "locataire.offre.licences-invalides")));
    }

    @Test
    void doitRefuserDesLicencesAbsentes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> QuotaLicences.demande(null, 5))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("licencesIncluses", "locataire.offre.licences-invalides")));
    }

    @Test
    void doitRefuserUnPlafondInferieurAuxLicencesIncluses() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> QuotaLicences.demande(10, 9))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("plafondLicences", "locataire.offre.plafond-invalide")));
    }

    @ParameterizedTest
    @CsvSource({"12, false", "15, false", "16, true"})
    void doitDireSiDesLicencesActivesDepassentLePlafond(long actives, boolean depasse) {
        // Arrange
        QuotaLicences quota = QuotaLicences.demande(10, 15);

        // Act
        boolean resultat = quota.estDepassePar(actives);

        // Assert
        assertThat(resultat).isEqualTo(depasse);
    }

    @Test
    void doitNeJamaisDepasserSansPlafond() {
        // Act
        boolean depasse = QuotaLicences.demande(0, null).estDepassePar(10_000);

        // Assert
        assertThat(depasse).isFalse();
    }

    @Test
    void doitRefuserUnModuleAlaFoisInclusEtOptionnel() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CompositionOffre(Set.of(ALERTE), Set.of(ALERTE)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("modulesOptionnels", "locataire.offre.module-en-double")));
    }

    @ParameterizedTest
    @CsvSource({"alerte, true", "surveillance, true", "eclosion, false"})
    void doitPermettreLesSeulsModulesDeLOffre(String module, boolean permis) {
        // Act
        boolean resultat = ESSENTIELLE.permet(new CodeModule(module));

        // Assert
        assertThat(resultat).isEqualTo(permis);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Alerte", "a"})
    void doitRapporterUnCodeDeModuleMalFormeSurLeChampDemande(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CodeModule.duChamp(code, "modulesInclus"))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("modulesInclus", "locataire.module-inconnu")));
    }

    @Test
    void doitLireUnCodeDeModuleBienForme() {
        // Act
        CodeModule module = CodeModule.duChamp("alerte", "modulesInclus");

        // Assert
        assertThat(module).isEqualTo(ALERTE);
    }

    @Test
    void doitRefuserDeRecomposerUneOffreAttribuee() {
        // Arrange
        Offre offre = offre();
        DefinitionOffre recomposee = new DefinitionOffre(new NomOffre("Essentielle"), new CompositionOffre(Set.of(SURVEILLANCE), Set.of()), DIX);

        // Act & Assert
        assertThatExceptionOfType(OffreEnUsage.class).isThrownBy(() -> offre.modifier(recomposee, true));
    }

    @Test
    void doitModifierLeNomEtLesLicencesDUneOffreAttribuee() {
        // Arrange
        Offre offre = offre();
        DefinitionOffre nouvelle = new DefinitionOffre(new NomOffre("Essentielle 2028"), ESSENTIELLE, QuotaLicences.demande(20, 30));

        // Act
        offre.modifier(nouvelle, true);

        // Assert
        assertThat(offre.definition()).isEqualTo(nouvelle);
    }

    @Test
    void doitRecomposerUneOffreNonAttribuee() {
        // Arrange
        Offre offre = offre();
        DefinitionOffre recomposee = new DefinitionOffre(new NomOffre("Essentielle"), new CompositionOffre(Set.of(SURVEILLANCE, ECLOSION), Set.of()), DIX);

        // Act
        offre.modifier(recomposee, false);

        // Assert
        assertThat(offre.definition().composition().inclus()).containsExactlyInAnyOrder(SURVEILLANCE, ECLOSION);
    }

    @Test
    void doitSouscrireUneOffreEtConserverLOffreQuandLesModulesChangent() {
        // Arrange
        OffreId offre = new OffreId(UUID.randomUUID());
        ModulesLocataire avant = new ModulesLocataire(new LocataireId(UUID.randomUUID()), Set.of());

        // Act
        ModulesLocataire apres = avant.souscrire(offre, Set.of(ECLOSION)).avecInactifs(Set.of(ALERTE));

        // Assert
        assertThat(apres.offre()).contains(offre);
        assertThat(apres.inactifs()).containsExactly(ALERTE);
    }

    @Test
    void doitAccepterUneCompositionFermeeSurSesDependances() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> POLITIQUE.verifierComposition(ESSENTIELLE));
    }

    @Test
    void doitAccepterUnOptionnelDontLaDependanceEstAussiOptionnelle() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> POLITIQUE.verifierComposition(new CompositionOffre(Set.of(), Set.of(SURVEILLANCE, ALERTE))));
    }

    @Test
    void doitRapporterChaqueErreurDeCompositionSurSonChamp() {
        // Arrange
        CompositionOffre composition = new CompositionOffre(Set.of(ALERTE, new CodeModule("inconnu")), Set.of(IDENTITE, ECLOSION));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> POLITIQUE.verifierComposition(composition))
                .extracting(ValidationEchouee::erreurs).asList().containsExactlyInAnyOrder(
                        new ErreurChamp("modulesInclus", "locataire.module-inconnu"),
                        new ErreurChamp("modulesInclus", "locataire.offre.dependance-hors-offre"),
                        new ErreurChamp("modulesOptionnels", "locataire.module-socle"),
                        new ErreurChamp("modulesOptionnels", "locataire.offre.dependance-hors-offre"));
    }

    @Test
    void doitDesactiverALAttributionTousLesModulesHorsSocleEtHorsInclus() {
        // Act
        Set<CodeModule> inactifs = POLITIQUE.inactifsALAttribution(ESSENTIELLE);

        // Assert
        assertThat(inactifs).containsExactlyInAnyOrder(ALERTE, ECLOSION);
    }

    @Test
    void doitPermettreLeSocleEtLesModulesDeLOffre() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> POLITIQUE.verifierAbonnement(Set.of(ECLOSION), ESSENTIELLE));
    }

    @Test
    void doitRefuserDActiverUnModuleHorsOffre() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> POLITIQUE.verifierAbonnement(Set.of(), ESSENTIELLE))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("inactifs", "locataire.module-hors-offre")));
    }

    private static Offre offre() {
        return new Offre(new OffreId(UUID.randomUUID()), new CodeOffre("essentielle"),
                new DefinitionOffre(new NomOffre("Essentielle"), ESSENTIELLE, DIX));
    }
}

package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteComptableNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ChargementComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceEnConflit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondancesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ObjetInterneInconnu;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Connecteur financier, envoi comptable et chargement comptable (VF-27, ADR 0161 et 0162). */
class ComptabiliteEntitesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f27a5e0-0000-4000-8000-000000000027"));
    private static final Instant LE = EchangesFabrique.LE;

    @Test
    void doitReglerUnConnecteurSurLaVersionLue() {
        // Act
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(LOCATAIRE, "sap-btp-odata");

        // Assert
        assertThat(connecteur.revision().version().numero()).isEqualTo(1);
        assertThat(connecteur.revision().auteur()).contains(EchangesFabrique.AUTEUR);
        assertThat(connecteur.parametres().acces().secret()).isPresent();
    }

    @Test
    void doitRendreEnsembleToutesLesErreursDuReglage() {
        // Arrange
        ConnecteurComptable.Acces sansJetonNiSecret = new ConnecteurComptable.Acces(Optional.of(new AdresseConnecteur(
                ComptabiliteFabrique.ADRESSE)), Optional.empty(), Optional.empty());
        CodeProtocole protocole = new CodeProtocole("sap-btp-odata");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConnecteurComptable.Parametres(protocole, sansJetonNiSecret,
                        Set.of(), ComptabiliteFabrique.cadences(24, 168), true))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(e -> e.champ() + ":" + e.code()).containsExactly(
                        "capacites:" + ConnecteurComptable.CAPACITES_VIDES, "jeton:" + ConnecteurComptable.JETON_REQUIS,
                        "secret:" + ConnecteurComptable.SECRET_REQUIS,
                        "frequenceBudgetsHeures:" + ConnecteurComptable.CADENCE_SANS_ECHANGE,
                        "frequenceFacturesHeures:" + ConnecteurComptable.CADENCE_SANS_ECHANGE));
    }

    @Test
    void doitAdmettreUneCadenceDesFacturesPourLesSeulsPaiements() {
        // Act
        ConnecteurComptable.Parametres parametres = new ConnecteurComptable.Parametres(new CodeProtocole("demonstration"),
                ConnecteurComptable.Acces.SANS_RESEAU, Set.of(CapaciteComptable.PAIEMENTS), ComptabiliteFabrique.cadences(0, 168), true);

        // Assert
        assertThat(parametres.capacites()).containsExactly(CapaciteComptable.PAIEMENTS);
    }

    @Test
    void doitAdmettreUneCadenceDesFacturesPourLesSeulesFactures() {
        // Act
        ConnecteurComptable.Parametres parametres = new ConnecteurComptable.Parametres(new CodeProtocole("demonstration"),
                ConnecteurComptable.Acces.SANS_RESEAU, Set.of(CapaciteComptable.FACTURES), ComptabiliteFabrique.cadences(0, 24), true);

        // Assert
        assertThat(parametres.capacites()).containsExactly(CapaciteComptable.FACTURES);
    }

    @Test
    void doitTraiterDesCapacitesAbsentesCommeVides() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConnecteurComptable.Parametres(
                new CodeProtocole("demonstration"), ConnecteurComptable.Acces.SANS_RESEAU, null, ComptabiliteFabrique.cadences(0, 0), true));
    }

    @Test
    void doitExigerQueLesDeuxAdressesVisentDesHotesAutorises() {
        // Arrange
        ConnecteurComptable.Parametres parametres = ComptabiliteFabrique.parametres("sap-btp-odata", ComptabiliteFabrique.TOUTES, true);
        HotesAutorises apiSeulement = new HotesAutorises(Set.of(ComptabiliteFabrique.HOTE));
        ConnecteurComptable.Acces jetonAilleurs = new ConnecteurComptable.Acces(parametres.acces().adresse(),
                Optional.of(new AdresseConnecteur("https://jetons.autre.example/token")), parametres.acces().secret());
        ConnecteurComptable.Parametres autres = new ConnecteurComptable.Parametres(parametres.protocole(), jetonAilleurs,
                parametres.capacites(), parametres.cadences(), true);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConnecteurComptable.Reglage(autres, apiSeulement))
                .satisfies(erreur -> assertThat(erreur.erreurs().getFirst().champ()).isEqualTo("jeton"));
    }

    @Test
    void doitRefuserUneAdresseDApiHorsDesHotesAutorises() {
        // Arrange
        ConnecteurComptable.Parametres parametres = ComptabiliteFabrique.parametres("sap-btp-odata", ComptabiliteFabrique.TOUTES, true);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConnecteurComptable.Reglage(parametres,
                HotesAutorises.AUCUN));
    }

    @Test
    void doitNAssurerUnEchangeQueSiLeConnecteurEstActif() {
        // Arrange
        ConnecteurComptable inactif = ComptabiliteFabrique.connecteur(LOCATAIRE, "demonstration", ComptabiliteFabrique.TOUTES, false);
        ConnecteurComptable budgets = ComptabiliteFabrique.connecteur(LOCATAIRE, "demonstration", Set.of(CapaciteComptable.BUDGETS),
                true);

        // Act
        List<Boolean> assures = List.of(inactif.assure(CapaciteComptable.BUDGETS), budgets.assure(CapaciteComptable.BUDGETS),
                budgets.assure(CapaciteComptable.ENGAGEMENTS));

        // Assert
        assertThat(assures).containsExactly(false, true, false);
    }

    @Test
    void doitExigerChaquePartieDuConnecteur() {
        // Arrange
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(LOCATAIRE, "demonstration");
        List<ThrowingCallable> appels = List.of(
                () -> new ConnecteurComptable(null, connecteur.parametres(), connecteur.revision()),
                () -> new ConnecteurComptable(LOCATAIRE, null, connecteur.revision()),
                () -> new ConnecteurComptable(LOCATAIRE, connecteur.parametres(), null),
                () -> new ConnecteurComptable.Reglage(null, HotesAutorises.AUCUN),
                () -> new ConnecteurComptable.Reglage(connecteur.parametres(), null),
                () -> new ConnecteurComptable.Acces(null, Optional.empty(), Optional.empty()),
                () -> new ConnecteurComptable.Acces(Optional.empty(), null, Optional.empty()),
                () -> new ConnecteurComptable.Acces(Optional.empty(), Optional.empty(), null),
                () -> new ConnecteurComptable.Parametres(null, ConnecteurComptable.Acces.SANS_RESEAU, ComptabiliteFabrique.TOUTES, ComptabiliteFabrique.cadences(0, 0), true),
                () -> new ConnecteurComptable.Parametres(new CodeProtocole("demonstration"), null, ComptabiliteFabrique.TOUTES, ComptabiliteFabrique.cadences(0, 0), true),
                () -> new ConnecteurComptable.Parametres(new CodeProtocole("demonstration"), ConnecteurComptable.Acces.SANS_RESEAU, ComptabiliteFabrique.TOUTES, null, true));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }

    @Test
    void doitTirerLaCleDIdempotenceDeLaNatureEtDuFait() {
        // Arrange
        UUID fait = UUID.fromString("0f27a5e0-0000-4000-8000-0000000000fa");

        // Act
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(LOCATAIRE, TypeEnvoiComptable.DEMANDE_CREDIT, fait);

        // Assert
        assertThat(envoi.cleIdempotence()).isEqualTo("DEMANDE_CREDIT-" + fait);
        assertThat(envoi.estDu(LE)).isTrue();
    }

    @Test
    void doitSuivreUnEnvoiComptableJusquASaRelance() {
        // Arrange
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(LOCATAIRE, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        EnvoiComptable abandonne = ComptabiliteFabrique.abandonne(envoi, LE);

        // Act
        EnvoiComptable relance = abandonne.relancer(LE.plusSeconds(10));

        // Assert
        assertThat(abandonne.suivi().etat()).isEqualTo(EtatEnvoi.ABANDONNE);
        assertThat(relance.suivi().etat()).isEqualTo(EtatEnvoi.EN_ATTENTE);
        assertThat(envoi.reussir(LE).suivi().etat()).isEqualTo(EtatEnvoi.ENVOYE);
        assertThat(envoi.differer(LE.plusSeconds(90)).suivi().prochainEssai()).contains(LE.plusSeconds(90));
        assertThat(relance.objet()).isEqualTo(envoi.objet());
    }

    @Test
    void doitRefuserUnObjetDEnvoiHorsBornes() {
        // Arrange
        EnvoiComptable.Contenu contenu = ComptabiliteFabrique.contenu(UUID.randomUUID(), UUID.randomUUID());
        UUID fait = UUID.randomUUID();
        List<ThrowingCallable> appels1 = List.of(
                () -> new EnvoiComptable.Objet(TypeEnvoiComptable.ENGAGEMENT, fait, null, contenu),
                () -> new EnvoiComptable.Objet(TypeEnvoiComptable.ENGAGEMENT, fait, " ", contenu),
                () -> new EnvoiComptable.Objet(TypeEnvoiComptable.ENGAGEMENT, fait, "R".repeat(41), contenu));
        List<ThrowingCallable> appels2 = List.of(
                () -> new EnvoiComptable.Objet(null, fait, "R", contenu),
                () -> new EnvoiComptable.Objet(TypeEnvoiComptable.ENGAGEMENT, null, "R", contenu),
                () -> new EnvoiComptable.Objet(TypeEnvoiComptable.ENGAGEMENT, fait, "R", null));

        // Act & Assert
        assertThat(List.of(appels1, appels2)).satisfiesExactly(liste -> assertThat(liste).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel)), liste -> assertThat(liste).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel)));
    }

    @Test
    void doitRefuserUnContenuDEnvoiInvalide() {
        // Arrange
        UUID id = UUID.randomUUID();
        LocalDate jour = LocalDate.parse("2026-12-01");
        List<ThrowingCallable> appels1 = List.of(
                () -> new EnvoiComptable.Contenu(id, id, jour, BigDecimal.ZERO, "CAD"),
                () -> new EnvoiComptable.Contenu(id, id, jour, new BigDecimal("1.234"), "CAD"),
                () -> new EnvoiComptable.Contenu(id, id, jour, BigDecimal.ONE, null),
                () -> new EnvoiComptable.Contenu(id, id, jour, BigDecimal.ONE, "cad"));
        List<ThrowingCallable> appels2 = List.of(
                () -> new EnvoiComptable.Contenu(null, id, jour, BigDecimal.ONE, "CAD"),
                () -> new EnvoiComptable.Contenu(id, null, jour, BigDecimal.ONE, "CAD"),
                () -> new EnvoiComptable.Contenu(id, id, null, BigDecimal.ONE, "CAD"),
                () -> new EnvoiComptable.Contenu(id, id, jour, null, "CAD"));

        // Act & Assert
        assertThat(List.of(appels1, appels2)).satisfiesExactly(liste -> assertThat(liste).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel)), liste -> assertThat(liste).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel)));
    }

    @Test
    void doitExigerChaquePartieDUnEnvoi() {
        // Arrange
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(LOCATAIRE, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        List<ThrowingCallable> appels = List.of(
                () -> new EnvoiComptable(null, LOCATAIRE, envoi.objet(), envoi.suivi()),
                () -> new EnvoiComptable(envoi.id(), null, envoi.objet(), envoi.suivi()),
                () -> new EnvoiComptable(envoi.id(), LOCATAIRE, null, envoi.suivi()),
                () -> new EnvoiComptable(envoi.id(), LOCATAIRE, envoi.objet(), null));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }

    @Test
    void doitConsignerUnChargementReussiOuEchoue() {
        // Act
        ChargementComptable echoue = ComptabiliteFabrique.chargement(LOCATAIRE, TypeChargement.FACTURES, LE, Optional.of("code"));

        // Assert
        assertThat(echoue.estReussi()).isFalse();
        assertThat(echoue.bilan()).isEqualTo(BilanChargement.VIDE);
        assertThat(ComptabiliteFabrique.chargement(LOCATAIRE, TypeChargement.BUDGETS, LE, Optional.empty()).estReussi()).isTrue();
    }

    @Test
    void doitRefuserUnChargementIncoherent() {
        // Arrange
        ChargementComptable.Deroulement deroulement = new ChargementComptable.Deroulement(TypeChargement.BUDGETS, Declenchement.PLANIFIE,
                LE, LE);
        ChargementComptableId id = new ChargementComptableId(UUID.randomUUID());
        BilanChargement lu = BilanChargement.VIDE.rejetee(new LigneRejetee(1, Optional.empty(), "m"));
        List<ThrowingCallable> appels1 = List.of(
                () -> new ChargementComptable(id, LOCATAIRE, deroulement, Optional.of("c"), lu),
                () -> new ChargementComptable.Deroulement(TypeChargement.BUDGETS, Declenchement.PLANIFIE, LE, LE.minusSeconds(1)));
        List<ThrowingCallable> appels2 = List.of(
                () -> new ChargementComptable.Deroulement(null, Declenchement.PLANIFIE, LE, LE),
                () -> new ChargementComptable.Deroulement(TypeChargement.BUDGETS, null, LE, LE),
                () -> new ChargementComptable.Deroulement(TypeChargement.BUDGETS, Declenchement.PLANIFIE, null, LE),
                () -> new ChargementComptable.Deroulement(TypeChargement.BUDGETS, Declenchement.PLANIFIE, LE, null),
                () -> new ChargementComptable(null, LOCATAIRE, deroulement, Optional.empty(), lu),
                () -> new ChargementComptable(id, null, deroulement, Optional.empty(), lu),
                () -> new ChargementComptable(id, LOCATAIRE, null, Optional.empty(), lu),
                () -> new ChargementComptable(id, LOCATAIRE, deroulement, null, lu),
                () -> new ChargementComptable(id, LOCATAIRE, deroulement, Optional.empty(), null));

        // Act & Assert
        assertThat(List.of(appels1, appels2)).satisfiesExactly(liste -> assertThat(liste).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel)), liste -> assertThat(liste).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel)));
    }

    @Test
    void doitPorterLeCodeStableDeChaqueRefus() {
        // Act
        List<ExceptionMetier> refus = List.of(new CapaciteComptableNonOfferte(), new ChargementComptableIntrouvable(),
                new ConnecteurComptableIntrouvable(), new CorrespondanceEnConflit(), new CorrespondanceIntrouvable(),
                new CorrespondancesTropNombreuses(), new EnvoiComptableIntrouvable(), new ObjetInterneInconnu());

        // Assert
        assertThat(refus).extracting(ExceptionMetier::code).containsExactly(CapaciteComptableNonOfferte.CODE,
                ChargementComptableIntrouvable.CODE, ConnecteurComptableIntrouvable.CODE, CorrespondanceEnConflit.CODE,
                CorrespondanceIntrouvable.CODE, CorrespondancesTropNombreuses.CODE, EnvoiComptableIntrouvable.CODE, ObjetInterneInconnu.CODE);
    }
}

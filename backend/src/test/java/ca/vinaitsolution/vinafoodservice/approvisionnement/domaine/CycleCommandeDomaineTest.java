package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.AvenantsTropNombreux;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeVide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.EnvoiNonEnEchec;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionCommencee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvenantId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ChangementAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Confirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CycleCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EchecsEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OrigineConfirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Cycle de vie d'une commande envoyée (VF-92, ADR 0206) : confirmation, annulation, avenant, échec d'envoi et renvoi. */
class CycleCommandeDomaineTest {

    private static final Acteur VALIDEUR = new Acteur("valideur-essai");
    private static final Instant ENVOYEE_LE = Instant.parse("2026-12-05T16:00:00Z");
    private static final Instant PLUS_TARD = Instant.parse("2026-12-06T09:00:00Z");
    private static final DenreeId POULET = CommandeFabrique.POULET;
    private static final DenreeId LAIT = CommandeFabrique.LAIT;

    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Test
    void doitConfirmerUneCommandeEnvoyeeEnLevantSonEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.consignerEchec(CanalEnvoi.COURRIEL, modification(commande));

        // Act
        commande.confirmer(OrigineConfirmation.INTERNE, modification(commande));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.CONFIRMEE);
        assertThat(commande.cycle().confirmation()).contains(new Confirmation(OrigineConfirmation.INTERNE, new Acte(VALIDEUR, PLUS_TARD)));
        assertThat(commande.cycle().echecs().estVide()).isTrue();
        assertThat(commande.revision().version().numero()).isEqualTo(4);
    }

    @Test
    void doitRefuserDeConfirmerUneCommandeQuiNEstPasEnvoyee() {
        // Arrange
        CommandeFournisseur commande = brouillon();

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> commande.confirmer(OrigineConfirmation.FOURNISSEUR, modification(commande)));
    }

    @Test
    void doitRefuserDeConfirmerSurUneVersionPerimee() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        Modification perimee = new Modification(new VersionAgregat(0), VALIDEUR, PLUS_TARD);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> commande.confirmer(OrigineConfirmation.INTERNE, perimee));
    }

    @Test
    void doitAnnulerUneCommandeEnvoyeeEnSignalantSonEmission() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        boolean etaitEmise = commande.annuler(new MotifAnnulation("  Site fermé  "), modification(commande), false);

        // Assert
        assertThat(etaitEmise).isTrue();
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.ANNULEE);
        assertThat(commande.cycle().annulation().orElseThrow().motif().valeur()).isEqualTo("Site fermé");
        assertThat(commande.cycle().annulation().orElseThrow().acte()).isEqualTo(new Acte(VALIDEUR, PLUS_TARD));
        assertThat(commande.suivi().envoyeeLe()).contains(ENVOYEE_LE);
    }

    @Test
    void doitAnnulerUnBrouillonSansEmission() {
        // Arrange
        CommandeFournisseur commande = brouillon();

        // Act
        boolean etaitEmise = commande.annuler(new MotifAnnulation("Doublon"), modification(commande), false);

        // Assert
        assertThat(etaitEmise).isFalse();
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.ANNULEE);
    }

    @Test
    void doitRefuserDAnnulerDeuxFois() {
        // Arrange
        CommandeFournisseur commande = brouillon();
        commande.annuler(new MotifAnnulation("Doublon"), modification(commande), false);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> commande.annuler(new MotifAnnulation("Encore"), modification(commande), false));
    }

    @Test
    void doitRefuserDAnnulerUneCommandeDontLaReceptionEstCommencee() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act & Assert
        assertThatExceptionOfType(ReceptionCommencee.class)
                .isThrownBy(() -> commande.annuler(new MotifAnnulation("Trop tard"), modification(commande), true));
    }

    @Test
    void doitEtablirUnAvenantQuiRemplaceLesQuantitesEtRevientAEnvoyee() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.confirmer(OrigineConfirmation.INTERNE, modification(commande));
        AvenantId id = new AvenantId(UUID.randomUUID());

        // Act
        Avenant avenant = commande.amender(new DemandeAvenant(id, new MotifAvenant("Hausse des présences"),
                Map.of(POULET, quantite("3"), LAIT, quantite("1"))), modification(commande), false);

        // Assert
        assertThat(avenant.id()).isEqualTo(id);
        assertThat(avenant.numero()).isEqualTo(1);
        assertThat(avenant.changements()).containsExactly(new ChangementAvenant(POULET, quantite("1"), quantite("3")));
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.ENVOYEE);
        assertThat(commande.cycle().avenant()).isEqualTo(1);
        assertThat(commande.cycle().confirmation()).isEmpty();
        assertThat(commande.lignes()).filteredOn(ligne -> ligne.denree().equals(POULET))
                .singleElement().satisfies(ligne -> assertThat(ligne.commandee().valeur()).isEqualByComparingTo("3"));
    }

    @Test
    void doitTrierLesChangementsDUnAvenantParDenree() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        Avenant avenant = commande.amender(new DemandeAvenant(new AvenantId(UUID.randomUUID()), new MotifAvenant("Ajustement"),
                Map.of(LAIT, quantite("2"), POULET, quantite("4"))), modification(commande), false);

        // Assert
        assertThat(avenant.changements()).extracting(ChangementAvenant::denree).containsExactly(POULET, LAIT);
    }

    @Test
    void doitNumeroterLAvenantSuivant() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.amender(demande(POULET, "2"), modification(commande), false);

        // Act
        Avenant second = commande.amender(demande(POULET, "5"), modification(commande), false);

        // Assert
        assertThat(second.numero()).isEqualTo(2);
        assertThat(second.changements()).containsExactly(new ChangementAvenant(POULET, quantite("2"), quantite("5")));
    }

    @Test
    void doitRefuserUnAvenantSurUneCommandeNonEnvoyee() {
        // Arrange
        CommandeFournisseur commande = brouillon();

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> commande.amender(demande(POULET, "2"), modification(commande), false));
    }

    @Test
    void doitRefuserUnAvenantApresLeDebutDeLaReception() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act & Assert
        assertThatExceptionOfType(ReceptionCommencee.class)
                .isThrownBy(() -> commande.amender(demande(POULET, "2"), modification(commande), true));
    }

    @Test
    void doitRefuserUnCentiemeAvenant() {
        // Arrange
        CommandeFournisseur commande = avecCycle(EtatCommandeFournisseur.ENVOYEE,
                new CycleCommandeFournisseur(Avenant.NUMERO_MAX, Optional.empty(), Optional.empty(), EchecsEnvoi.AUCUN));

        // Act & Assert
        assertThatExceptionOfType(AvenantsTropNombreux.class)
                .isThrownBy(() -> commande.amender(demande(POULET, "2"), modification(commande), false));
    }

    @Test
    void doitRefuserUnAvenantSurUneDenreeAbsenteDeLaCommande() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        DenreeId absente = new DenreeId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> commande.amender(demande(absente, "2"), modification(commande), false))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp(
                        CommandeFournisseur.CHAMP_LIGNES, CommandeFournisseur.AVENANT_LIGNE_INCONNUE)));
    }

    @Test
    void doitRefuserUnAvenantQuiNeChangeRien() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> commande.amender(demande(POULET, "1.000"), modification(commande), false))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp(
                        CommandeFournisseur.CHAMP_LIGNES, CommandeFournisseur.AVENANT_SANS_CHANGEMENT)));
    }

    @Test
    void doitRefuserUnAvenantQuiVideLaCommande() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        DemandeAvenant vide = new DemandeAvenant(new AvenantId(UUID.randomUUID()), new MotifAvenant("Plus rien"),
                Map.of(POULET, QuantiteCommandee.AUCUNE, LAIT, QuantiteCommandee.AUCUNE));

        // Act & Assert
        assertThatExceptionOfType(CommandeVide.class).isThrownBy(() -> commande.amender(vide, modification(commande), false));
    }

    @Test
    void doitConsignerLEchecDUnCanalUneSeuleFois() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.consignerEchec(CanalEnvoi.API, modification(commande));
        long version = commande.revision().version().numero();

        // Act
        boolean change = commande.consignerEchec(CanalEnvoi.API, modification(commande));

        // Assert
        assertThat(change).isFalse();
        assertThat(commande.cycle().echecs().api()).contains(PLUS_TARD);
        assertThat(commande.revision().version().numero()).isEqualTo(version);
    }

    @Test
    void doitIgnorerLEchecDUneCommandeConfirmee() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.confirmer(OrigineConfirmation.INTERNE, modification(commande));

        // Act
        boolean change = commande.consignerEchec(CanalEnvoi.COURRIEL, modification(commande));

        // Assert
        assertThat(change).isFalse();
        assertThat(commande.cycle().echecs().estVide()).isTrue();
    }

    @Test
    void doitLeverLEchecDUnCanalALAccuse() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.consignerEchec(CanalEnvoi.API, modification(commande));
        commande.consignerEchec(CanalEnvoi.COURRIEL, modification(commande));

        // Act
        boolean change = commande.accuser(CanalEnvoi.API, modification(commande));

        // Assert
        assertThat(change).isTrue();
        assertThat(commande.cycle().echecs().canaux()).containsExactly(CanalEnvoi.COURRIEL);
    }

    @Test
    void doitIgnorerUnAccuseSansEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        boolean change = commande.accuser(CanalEnvoi.API, modification(commande));

        // Assert
        assertThat(change).isFalse();
    }

    @Test
    void doitRenvoyerSurLesSeulsCanauxEnEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.consignerEchec(CanalEnvoi.COURRIEL, modification(commande));

        // Act
        Set<CanalEnvoi> canaux = commande.renvoyer(modification(commande));

        // Assert
        assertThat(canaux).containsExactly(CanalEnvoi.COURRIEL);
        assertThat(commande.cycle().echecs().estVide()).isTrue();
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.ENVOYEE);
    }

    @Test
    void doitRefuserDeRenvoyerSansEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act & Assert
        assertThatExceptionOfType(EnvoiNonEnEchec.class).isThrownBy(() -> commande.renvoyer(modification(commande)));
    }

    @Test
    void doitLeverLesEchecsALAvenant() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        commande.consignerEchec(CanalEnvoi.API, modification(commande));

        // Act
        commande.amender(demande(POULET, "2"), modification(commande), false);

        // Assert
        assertThat(commande.cycle().echecs().estVide()).isTrue();
    }

    private CommandeFournisseur brouillon() {
        return fabrique.commande(new LocataireId(UUID.randomUUID()));
    }

    /** Commande envoyée (version 2) : soumise par le chef, validée par une autre personne. */
    private CommandeFournisseur envoyee() {
        CommandeFournisseur commande = brouillon();
        commande.soumettre(new Modification(new VersionAgregat(0), CommandeFabrique.CHEF, ENVOYEE_LE));
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ENVOYEE_LE));
        return commande;
    }

    private CommandeFournisseur avecCycle(EtatCommandeFournisseur etat, CycleCommandeFournisseur cycle) {
        CommandeFournisseur envoyee = envoyee();
        return new CommandeFournisseur(envoyee.id(), envoyee.locataire(), envoyee.entete(), new CommandeFournisseur.Contenu(
                envoyee.preparation(), new CommandeFournisseur.Suivi(etat, envoyee.revision(), envoyee.suivi().validation(),
                envoyee.suivi().envoyeeLe()), cycle, envoyee.lignes()));
    }

    private static DemandeAvenant demande(DenreeId denree, String quantite) {
        return new DemandeAvenant(new AvenantId(UUID.randomUUID()), new MotifAvenant("Ajustement"), Map.of(denree, quantite(quantite)));
    }

    private static QuantiteCommandee quantite(String valeur) {
        return new QuantiteCommandee(new BigDecimal(valeur));
    }

    private static Modification modification(CommandeFournisseur commande) {
        return new Modification(commande.revision().version(), VALIDEUR, PLUS_TARD);
    }
}

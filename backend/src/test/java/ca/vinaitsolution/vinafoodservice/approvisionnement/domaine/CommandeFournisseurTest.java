package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonModifiable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeSansLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeVide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LignesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Commande à un fournisseur (VF-09, ADR 0122) : préparation, ajustement, soumission, validation et retour, sur la version lue. */
class CommandeFournisseurTest {

    private static final Acteur CHEF = new Acteur("chef-essai");
    private static final Acteur CONSEILLER = new Acteur("conseiller-essai");
    private static final Instant PREPAREE = Instant.parse("2026-12-05T14:00:00Z");
    private static final Instant PLUS_TARD = Instant.parse("2026-12-05T15:00:00Z");
    private static final DenreeId POULET = new DenreeId(UUID.randomUUID());
    private static final DenreeId LAIT = new DenreeId(UUID.randomUUID());

    @Test
    void doitPreparerUnBrouillonEnVersionZero() {
        // Act
        CommandeFournisseur commande = commande();

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.BROUILLON);
        assertThat(commande.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(commande.preparation()).isEqualTo(new Acte(CHEF, PREPAREE));
        assertThat(commande.suivi().envoyeeLe()).isEmpty();
        assertThat(commande.montant()).isEqualByComparingTo("110.90");
        assertThat(commande.entete().numero().valeur()).isEqualTo("C-2026-0001");
    }

    @Test
    void doitRefuserUneCommandeSansLigne() {
        // Act & Assert
        assertThatExceptionOfType(CommandeSansLigne.class).isThrownBy(() -> CommandeFournisseur.exigerLignes(List.of()));
    }

    @Test
    void doitRefuserUneCommandeDePlusDeCinqCentsLignes() {
        // Arrange
        List<LigneCommandeFournisseur> lignes = Collections.nCopies(CommandeFournisseur.LIGNES_MAX + 1, ligne(POULET, "1", "89.50"));

        // Act & Assert
        assertThatExceptionOfType(LignesTropNombreuses.class).isThrownBy(() -> CommandeFournisseur.exigerLignes(lignes));
    }

    @Test
    void doitAdmettreCinqCentsLignes() {
        // Arrange
        List<LigneCommandeFournisseur> lignes = Collections.nCopies(CommandeFournisseur.LIGNES_MAX, ligne(POULET, "1", "89.50"));

        // Act
        CommandeFournisseur.exigerLignes(lignes);

        // Assert
        assertThat(lignes).hasSize(CommandeFournisseur.LIGNES_MAX);
    }

    @Test
    void doitAjusterLaQuantiteEnGardantLaProposition() {
        // Arrange
        CommandeFournisseur commande = commande();

        // Act
        commande.commander(LAIT, new QuantiteCommandee(new BigDecimal("3")), modification(0, CHEF));

        // Assert
        LigneCommandeFournisseur lait = commande.lignes().get(1);
        assertThat(lait.commandee().valeur()).isEqualByComparingTo("3");
        assertThat(lait.proposee()).isEqualByComparingTo("1");
        assertThat(commande.revision().version().numero()).isEqualTo(1);
        assertThat(commande.lignes().get(0).commandee().valeur()).isEqualByComparingTo("1");
    }

    @Test
    void doitRefuserUnAjustementSurUneVersionPerimee() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.commander(LAIT, QuantiteCommandee.AUCUNE, modification(0, CHEF));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> commande.commander(LAIT, QuantiteCommandee.AUCUNE, modification(0, CHEF)));
    }

    @Test
    void doitRefuserUneDenreeAbsenteDeLaCommande() {
        // Arrange
        CommandeFournisseur commande = commande();
        DenreeId farine = new DenreeId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(LigneIntrouvable.class)
                .isThrownBy(() -> commande.commander(farine, QuantiteCommandee.AUCUNE, modification(0, CHEF)));
    }

    @Test
    void doitRefuserUnAjustementApresLaSoumission() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));

        // Act & Assert
        assertThatExceptionOfType(CommandeNonModifiable.class)
                .isThrownBy(() -> commande.commander(LAIT, QuantiteCommandee.AUCUNE, modification(1, CHEF)));
    }

    @Test
    void doitSoumettreLeBrouillon() {
        // Arrange
        CommandeFournisseur commande = commande();

        // Act
        commande.soumettre(modification(0, CHEF));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.A_VALIDER);
        assertThat(commande.suivi().validation().soumission()).contains(new Acte(CHEF, PLUS_TARD));
        assertThat(commande.suivi().validation().decision()).isEmpty();
    }

    @Test
    void doitRefuserDeSoumettreUneCommandeSansQuantite() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.commander(POULET, QuantiteCommandee.AUCUNE, modification(0, CHEF));
        commande.commander(LAIT, QuantiteCommandee.AUCUNE, modification(1, CHEF));

        // Act & Assert
        assertThatExceptionOfType(CommandeVide.class).isThrownBy(() -> commande.soumettre(modification(2, CHEF)));
    }

    @Test
    void doitSoumettreUneCommandeDontUneSeuleLigneEstCommandee() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.commander(POULET, QuantiteCommandee.AUCUNE, modification(0, CHEF));

        // Act
        commande.soumettre(modification(1, CHEF));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.A_VALIDER);
    }

    @Test
    void doitRefuserDeSoumettreDeuxFois() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> commande.soumettre(modification(1, CHEF)));
    }

    @Test
    void doitValiderEtEnvoyerLaCommandeSoumiseParUneAutrePersonne() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));

        // Act
        commande.valider(modification(1, CONSEILLER));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.ENVOYEE);
        assertThat(commande.suivi().envoyeeLe()).contains(PLUS_TARD);
        assertThat(commande.suivi().validation().decision()).contains(new Acte(CONSEILLER, PLUS_TARD));
        assertThat(commande.suivi().validation().commentaire()).isEmpty();
    }

    @Test
    void doitRefuserLaValidationParLAuteurDeLaSoumission() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));

        // Act & Assert
        assertThatExceptionOfType(ValidationParLAuteur.class).isThrownBy(() -> commande.valider(modification(1, CHEF)));
    }

    @Test
    void doitRefuserLaValidationDUnBrouillon() {
        // Arrange
        CommandeFournisseur commande = commande();

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> commande.valider(modification(0, CONSEILLER)));
    }

    @Test
    void doitRetournerLaCommandeAuBrouillonAvecLeCommentaire() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));
        Commentaire commentaire = new Commentaire("Réduisez le lait.");

        // Act
        commande.retourner(commentaire, modification(1, CONSEILLER));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.BROUILLON);
        assertThat(commande.suivi().validation().commentaire()).contains(commentaire);
        assertThat(commande.suivi().envoyeeLe()).isEmpty();
        assertThat(commande.revision().version().numero()).isEqualTo(2);
    }

    @Test
    void doitRefuserLeRetourDUneCommandeEnvoyee() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));
        commande.valider(modification(1, CONSEILLER));

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> commande.retourner(new Commentaire("Trop tard."), modification(2, CONSEILLER)));
    }

    @Test
    void doitRefuserUneTransitionSurUneVersionPerimeeAvantDeJugerLEtat() {
        // Arrange
        CommandeFournisseur commande = commande();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> commande.valider(modification(3, CONSEILLER)));
    }

    @Test
    void doitPermettreAuMemeChefDeSoumettreDeNouveauApresUnRetour() {
        // Arrange
        CommandeFournisseur commande = commande();
        commande.soumettre(modification(0, CHEF));
        commande.retourner(new Commentaire("Réduisez le lait."), modification(1, CONSEILLER));

        // Act
        commande.soumettre(modification(2, CHEF));

        // Assert
        assertThat(commande.etat()).isEqualTo(EtatCommandeFournisseur.A_VALIDER);
        assertThat(commande.suivi().validation().commentaire()).isEmpty();
    }

    static CommandeFournisseur commande() {
        LocalDate lundi = LocalDate.of(2026, 12, 7);
        CommandeFournisseur.Entete entete = new CommandeFournisseur.Entete(NumeroCommandeFournisseur.de(2026, 1),
                new SiteId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()),
                new CommandeFournisseur.Livraison(new PeriodeBesoins(lundi, lundi.plusDays(2)), lundi));
        return CommandeFournisseur.preparer(new CommandeId(UUID.randomUUID()), new LocataireId(UUID.randomUUID()), entete,
                new CommandeFournisseur.Preparation(new Acte(CHEF, PREPAREE), List.of(ligne(POULET, "1", "89.50"), ligne(LAIT, "1", "21.40"))));
    }

    static LigneCommandeFournisseur ligne(DenreeId denree, String quantite, String prix) {
        return new LigneCommandeFournisseur(new LigneCommandeFournisseur.Article(denree, "Denrée", new UniteId(UUID.randomUUID()),
                new ArticleId(UUID.randomUUID()), new Conditionnement("N-1", "Caisse de 18", new BigDecimal("18"))),
                new Besoin.Quantites(new BigDecimal("9"), BigDecimal.ZERO, BigDecimal.ZERO), new BigDecimal(quantite),
                new QuantiteCommandee(new BigDecimal(quantite)), new BigDecimal(prix));
    }

    private static Modification modification(long versionLue, Acteur auteur) {
        return new Modification(new VersionAgregat(versionLue), auteur, PLUS_TARD);
    }
}

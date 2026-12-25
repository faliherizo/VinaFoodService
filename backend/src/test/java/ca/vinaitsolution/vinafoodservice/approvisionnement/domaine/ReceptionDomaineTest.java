package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ArticlesAConstater;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonEnvoyee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionAttesteeFigee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionDejaCommencee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EcartLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroDemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Réception d'une commande envoyée (VF-10, EF-39 à EF-42) : constats, écarts, retours, attestation, entrées et remboursement. */
class ReceptionDomaineTest {

    private static final DenreeId LAIT = CommandeFabrique.LAIT;
    private static final DenreeId POULET = CommandeFabrique.POULET;

    private final ReceptionFabrique fabrique = new ReceptionFabrique();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitAttendreLesSeulesLignesCommandees() {
        // Arrange
        CommandeFournisseur brouillon = new CommandeFabrique().commande(locataire);
        brouillon.commander(LAIT, QuantiteCommandee.AUCUNE, new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF,
                ReceptionFabrique.ENVOYEE));
        brouillon.soumettre(new Modification(new VersionAgregat(1), CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        brouillon.valider(new Modification(new VersionAgregat(2), CommandeFabrique.CONSEILLER, ReceptionFabrique.ENVOYEE));

        // Act
        Reception reception = fabrique.commencer(brouillon);

        // Assert
        assertThat(reception.entete().articles()).extracting(article -> article.denree()).containsExactly(POULET);
        assertThat(reception.etat()).isEqualTo(EtatReception.EN_COURS);
        assertThat(reception.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(reception.entete().origine().numero()).isEqualTo(brouillon.entete().numero());
    }

    @Test
    void doitRefuserDeReceptionnerUneCommandeNonEnvoyee() {
        // Arrange
        CommandeFournisseur brouillon = new CommandeFabrique().commande(locataire);

        // Act & Assert
        assertThatThrownBy(() -> fabrique.commencer(brouillon)).isInstanceOf(CommandeNonEnvoyee.class);
    }

    @Test
    void doitGarderLeDernierConstatDUneDenreeEtNoterLesNouveaux() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("2"), ReceptionFabrique.par(0));

        // Act
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));

        // Assert
        assertThat(reception.suivi().constats()).singleElement().satisfies(constat -> assertThat(constat.constat().livree().valeur())
                .isEqualByComparingTo("1"));
        assertThat(reception.nouveauxConstats()).hasSize(2);
        assertThat(reception.revision().version().numero()).isEqualTo(2);
        assertThat(reception.nouvelleAttestation()).isEmpty();
    }

    @Test
    void doitRefuserLeConstatDUneDenreeNonCommandee() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));

        // Act & Assert
        assertThatThrownBy(() -> reception.constater(new DenreeId(UUID.randomUUID()), ReceptionFabrique.conforme("1"),
                ReceptionFabrique.par(0))).isInstanceOf(LigneIntrouvable.class);
    }

    @Test
    void doitRefuserUnConstatSurUneVersionDepassee() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));

        // Act & Assert
        assertThatThrownBy(() -> reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(3)))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserLAttestationTantQuUnArticleNEstPasConstate() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));

        // Act & Assert
        assertThatThrownBy(() -> reception.attester(ReceptionFabrique.par(1))).isInstanceOf(ArticlesAConstater.class);
    }

    @Test
    void doitMettreEnInventaireCeQuiEstGardeAuPrixDuLivre() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.nonConforme("1.5", "0.5"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.substitue("1", "24"), ReceptionFabrique.par(1));

        // Act
        Attestation attestation = reception.attester(ReceptionFabrique.par(2));

        // Assert
        assertThat(reception.etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(reception.suivi().attestee()).contains(attestation.par());
        assertThat(attestation.entrees()).extracting(EntreeRecue::denree).containsExactlyInAnyOrder(POULET, LAIT);
        EntreeRecue poulet = attestation.entrees().stream().filter(entree -> entree.denree().equals(POULET)).findFirst().orElseThrow();
        assertThat(poulet.quantite().valeur()).isEqualByComparingTo("18");
        assertThat(poulet.coutUnitaire()).isEqualByComparingTo("4.972222");
        EntreeRecue lait = attestation.entrees().stream().filter(entree -> entree.denree().equals(LAIT)).findFirst().orElseThrow();
        assertThat(lait.coutUnitaire()).isEqualByComparingTo("1.5");
        assertThat(lait.peremption()).isEmpty();
        assertThat(lait.lot()).isEmpty();
        assertThat(reception.nouvelleAttestation()).contains(attestation);
    }

    @Test
    void doitDemanderLeRemboursementDesRetours() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));

        // Act
        Attestation attestation = reception.attester(ReceptionFabrique.par(2));

        // Assert
        DemandeRemboursement demande = attestation.demande().orElseThrow();
        assertThat(demande.numero().valeur()).isEqualTo("R" + reception.entete().origine().numero().valeur().substring(1));
        assertThat(demande.montant()).isEqualByComparingTo("89.50");
        assertThat(demande.retours()).singleElement().satisfies(retour -> assertThat(retour.nom()).isEqualTo("Poitrine de poulet"));
        assertThat(attestation.entrees()).extracting(EntreeRecue::denree).containsExactly(LAIT);
    }

    @Test
    void doitAttesterSansDemandeQuandToutEstConforme() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("0"), ReceptionFabrique.par(1));

        // Act
        Attestation attestation = reception.attester(ReceptionFabrique.par(2));

        // Assert
        assertThat(attestation.demande()).isEmpty();
        assertThat(attestation.entrees()).singleElement().satisfies(entree -> {
            assertThat(entree.peremption()).isPresent();
            assertThat(entree.lot()).contains(ReceptionFabrique.LOT);
        });
    }

    @Test
    void doitFigerUneReceptionAttestee() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));

        // Act & Assert
        assertThatThrownBy(() -> reception.constater(POULET, ReceptionFabrique.conforme("2"), ReceptionFabrique.par(3)))
                .isInstanceOf(ReceptionAttesteeFigee.class);
    }

    @Test
    void doitCalculerLEcartAuBon() {
        // Arrange
        BigDecimal commandee = new BigDecimal("2");

        // Act
        List<EcartLivraison> ecarts = List.of(EcartLivraison.entre(commandee, new BigDecimal("2.000")),
                EcartLivraison.entre(commandee, BigDecimal.ONE), EcartLivraison.entre(commandee, BigDecimal.TEN));

        // Assert
        assertThat(ecarts).containsExactly(EcartLivraison.EXACT, EcartLivraison.MANQUANT, EcartLivraison.EN_TROP);
    }

    @Test
    void doitRefuserUnRetourSuperieurALaLivraison() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ReceptionFabrique.nonConforme("1", "2"))
                .extracting(refus -> refus.erreurs().getFirst().code()).isEqualTo(ConstatArticle.RETOUR_SUPERIEUR);
    }

    @Test
    void doitExigerQuUneSubstitutionRefuseeSoitRetourneeEnEntier() {
        // Arrange
        Substitution refusee = new Substitution("Crème 15 %", Optional.empty(), false);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConstatArticle(new QuantiteRecue(BigDecimal.TWO),
                        Optional.of(new Retour(ReceptionFabrique.QUALITE, new QuantiteRecue(BigDecimal.ONE))), Optional.of(refusee), Optional.empty(),
                        Optional.empty(), Optional.empty()))
                .extracting(refus -> refus.erreurs().getFirst().code()).isEqualTo(ConstatArticle.SUBSTITUTION_A_RETOURNER);
    }

    @Test
    void doitAccepterUneSubstitutionRefuseeRetourneeEnEntier() {
        // Arrange
        Substitution refusee = new Substitution("Crème 15 %", Optional.empty(), false);

        // Act
        ConstatArticle constat = new ConstatArticle(new QuantiteRecue(BigDecimal.TWO), Optional.of(new Retour(ReceptionFabrique.QUALITE,
                new QuantiteRecue(BigDecimal.TWO))), Optional.of(refusee), Optional.empty(), Optional.empty(),
                Optional.empty());

        // Assert
        assertThat(constat.acceptee()).isEqualByComparingTo("0");
        assertThat(constat.prixEffectif(BigDecimal.TEN)).isEqualByComparingTo("10");
    }

    @Test
    void doitRefuserUneSubstitutionSansRetour() {
        // Arrange
        Substitution refusee = new Substitution("Crème 15 %", Optional.empty(), false);

        // Act & Assert
        assertThatThrownBy(() -> new ConstatArticle(new QuantiteRecue(BigDecimal.ONE), Optional.empty(), Optional.of(refusee),
                Optional.empty(), Optional.empty(), Optional.empty())).isInstanceOf(ValidationEchouee.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "100000", "1.0001"})
    void doitRefuserUneQuantiteLivreeHorsBornes(String quantite) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> QuantiteRecue.livree(new BigDecimal(quantite)))
                .extracting(refus -> refus.erreurs().getFirst().champ()).isEqualTo("quantiteLivree");
    }

    @Test
    void doitExigerUneQuantiteLivree() {
        // Act & Assert
        assertThatThrownBy(() -> QuantiteRecue.livree(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneQuantiteRetourneeNulle() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> QuantiteRecue.retournee(BigDecimal.ZERO))
                .extracting(refus -> refus.erreurs().getFirst().champ()).isEqualTo("quantiteRetournee");
    }

    @Test
    void doitAccepterUneQuantiteRetourneePositive() {
        // Act
        QuantiteRecue quantite = QuantiteRecue.retournee(new BigDecimal("0.5"));

        // Assert
        assertThat(quantite.valeur()).isEqualByComparingTo("0.5");
    }

    @Test
    void doitRefuserUneQuantiteRetourneeAbsente() {
        // Act & Assert
        assertThatThrownBy(() -> QuantiteRecue.retournee(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserDeConstruireUneQuantiteHorsBornes() {
        // Act & Assert
        assertThatThrownBy(() -> new QuantiteRecue(new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "12345678901234567890123456789012345678901"})
    void doitRefuserUnBonDeLivraisonInvalide(String numero) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new BonLivraison(numero))
                .extracting(refus -> refus.erreurs().getFirst().code()).isEqualTo(BonLivraison.INVALIDE);
    }

    @Test
    void doitRefuserUnBonDeLivraisonAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> new BonLivraison(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRetirerLesEspacesDuBonDeLivraison() {
        // Act
        BonLivraison bon = new BonLivraison("  BL-88412 ");

        // Assert
        assertThat(bon.numero()).isEqualTo("BL-88412");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1000000", "1.00001"})
    void doitRefuserUnPrixDeSubstitutionInvalide(String prix) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Substitution("Lait 1 %", Optional.of(new BigDecimal(prix)),
                true)).extracting(refus -> refus.erreurs().getFirst().code()).isEqualTo(Substitution.PRIX_INVALIDE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void doitRefuserUneSubstitutionSansDescription(String description) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Substitution(description, Optional.empty(), true))
                .extracting(refus -> refus.erreurs().getFirst().code()).isEqualTo(Substitution.DESCRIPTION_INVALIDE);
    }

    @Test
    void doitRefuserUneDescriptionDeSubstitutionTropLongueOuAbsente() {
        // Arrange
        String longue = "x".repeat(Substitution.DESCRIPTION_MAXIMUM + 1);

        // Act & Assert
        assertThatThrownBy(() -> List.of(new Substitution(longue, Optional.empty(), true))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneSubstitutionSansDescriptionNulle() {
        // Act & Assert
        assertThatThrownBy(() -> new Substitution(null, Optional.empty(), true)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDeriverLeNumeroDeLaDemandeDeCeluiDeLaCommande() {
        // Act
        NumeroDemandeRemboursement numero = NumeroDemandeRemboursement.de(NumeroCommandeFournisseur.de(2026, 142));

        // Assert
        assertThat(numero.valeur()).isEqualTo("R-2026-0142");
    }

    @Test
    void doitRefuserUnNumeroDeDemandeMalForme() {
        // Act & Assert
        assertThatThrownBy(() -> new NumeroDemandeRemboursement("X-1")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneDemandeSansRetour() {
        // Arrange
        NumeroDemandeRemboursement numero = new NumeroDemandeRemboursement("R-2026-0001");

        // Act & Assert
        assertThatThrownBy(() -> new DemandeRemboursement(numero, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitNommerLesCodesDeLaReception() {
        // Act
        List<String> codes = List.of(new CommandeNonEnvoyee().code(), new ReceptionDejaCommencee().code(), new ReceptionAttesteeFigee().code(),
                new ArticlesAConstater().code(), new ReceptionIntrouvable().code(), PermissionApprovisionnement.RECEVOIR.code());

        // Assert
        assertThat(codes).containsExactly("approvisionnement.reception.commande-non-envoyee", "approvisionnement.reception.deja-commencee",
                "approvisionnement.reception.attestee", "approvisionnement.reception.articles-a-constater",
                "approvisionnement.reception.introuvable", "approvisionnement.recevoir");
    }
}

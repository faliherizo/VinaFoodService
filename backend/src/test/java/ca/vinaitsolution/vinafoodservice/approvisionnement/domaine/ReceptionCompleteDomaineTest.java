package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.PhotosEssai;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.AucunReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoSansNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PlafondPhotos;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionAttesteeFigee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionDejaCommencee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SansReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SubstitutDejaAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.AdmissionPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Réception complète (VF-91, EF-39, EF-41 ; ADR 0203) : livraison partielle avec reliquat attendu, réception suivante du reliquat,
 * solde explicite avec motif, photos de non-conformité.
 */
class ReceptionCompleteDomaineTest {

    private static final DenreeId LAIT = CommandeFabrique.LAIT;
    private static final DenreeId POULET = CommandeFabrique.POULET;
    private static final Reception.Bon BON_2 = new Reception.Bon(new BonLivraison("BL-2"), ReceptionFabrique.LIVRAISON.plusDays(2));
    private static final Acte DEUXIEME = new Acte(CommandeFabrique.CHEF, Instant.parse("2026-12-09T09:00:00Z"));

    private final ReceptionFabrique fabrique = new ReceptionFabrique();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    /** Poulet livré en entier, lait à moitié ; attestée avec le reliquat attendu (version 3). */
    private Reception partielle() {
        return partielle(fabrique, locataire);
    }

    private static Reception partielle(ReceptionFabrique fabrique, LocataireId locataire) {
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2), true);
        return reception;
    }

    private static PhotoNonConformite.Deposee deposee() {
        return new PhotoNonConformite.Deposee(new PhotoId(UUID.randomUUID()), AdmissionPhoto.admettre(PhotosEssai.png()),
                new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
    }

    @Test
    void doitGarderLeReliquatAttenduALAttestationDUneLivraisonPartielle() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));

        // Act
        Attestation attestation = reception.attester(ReceptionFabrique.par(2), true);

        // Assert
        assertThat(reception.etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(reception.reliquat()).isEqualTo(Reliquat.ATTENDU);
        assertThat(reception.suivi().solde()).isEmpty();
        assertThat(reception.articlesRestants()).singleElement().satisfies(article -> {
            assertThat(article.denree()).isEqualTo(LAIT);
            assertThat(article.commande().quantite()).isEqualByComparingTo("0.5");
            assertThat(article.commande().prix()).isEqualByComparingTo("21.40");
        });
        assertThat(attestation.entrees()).extracting(entree -> entree.quantite().valeur()).map(BigDecimal::toPlainString)
                .containsExactlyInAnyOrder("18.000", "8.000");
    }

    @Test
    void doitSolderLaCommandeALAttestationParDefaut() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));

        // Act
        reception.attester(ReceptionFabrique.par(2));

        // Assert
        assertThat(reception.reliquat()).isEqualTo(Reliquat.AUCUN);
    }

    @Test
    void doitRefuserDAttendreUnReliquatQuandToutEstLivre() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(LAIT, ReceptionFabrique.conforme("2"), ReceptionFabrique.par(1));

        // Act
        Throwable refus = catchThrowable(() -> reception.attester(ReceptionFabrique.par(2), true));

        // Assert
        assertThat(refus).isInstanceOf(SansReliquat.class).hasMessageContaining(SansReliquat.CODE);
        assertThat(reception.etat()).isEqualTo(EtatReception.EN_COURS);
        assertThat(reception.nouvelleAttestation()).isEmpty();
    }

    @Test
    void doitAttendreTouteLaQuantiteDUnArticleNonConstate() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        ArticleAttendu lait = reception.entete().articles().stream().filter(article -> article.denree().equals(LAIT)).findFirst()
                .orElseThrow();
        reception.constater(POULET, ReceptionFabrique.conforme("3"), ReceptionFabrique.par(0));

        // Act
        BigDecimal restante = reception.restante(lait);

        // Assert
        assertThat(restante).isEqualByComparingTo("1");
        assertThat(reception.articlesRestants()).extracting(ArticleAttendu::denree).containsExactly(LAIT);
    }

    @Test
    void doitCommencerLaReceptionSuivanteDuSeulReliquat() {
        // Arrange
        Reception precedente = partielle();
        ReceptionId id = new ReceptionId(UUID.randomUUID());

        // Act
        Reception suivante = Reception.commencerSuivante(id, precedente, BON_2, DEUXIEME);

        // Assert
        assertThat(suivante.id()).isEqualTo(id);
        assertThat(suivante.rang()).isEqualTo(2);
        assertThat(suivante.locataire()).isEqualTo(locataire);
        assertThat(suivante.entete().origine()).isEqualTo(precedente.entete().origine());
        assertThat(suivante.entete().bon()).isEqualTo(BON_2);
        assertThat(suivante.entete().commencee()).isEqualTo(DEUXIEME);
        assertThat(suivante.etat()).isEqualTo(EtatReception.EN_COURS);
        assertThat(suivante.reliquat()).isEqualTo(Reliquat.AUCUN);
        assertThat(suivante.revision()).isEqualTo(Revision.initiale(DEUXIEME.par(), DEUXIEME.le()));
        assertThat(suivante.entete().articles()).singleElement().satisfies(article -> {
            assertThat(article.denree()).isEqualTo(LAIT);
            assertThat(article.commande().quantite()).isEqualByComparingTo("0.5");
        });
    }

    @Test
    void doitRefuserUneReceptionSuivanteDUneReceptionEnCours() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        ReceptionId id = new ReceptionId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> Reception.commencerSuivante(id, enCours, BON_2, DEUXIEME)).isInstanceOf(ReceptionDejaCommencee.class);
    }

    @Test
    void doitRefuserUneReceptionSuivanteDUneCommandeToutLivree() {
        // Arrange
        Reception soldee = fabrique.commencer(fabrique.envoyee(locataire));
        soldee.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        soldee.constater(LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        soldee.attester(ReceptionFabrique.par(2));
        ReceptionId id = new ReceptionId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> Reception.commencerSuivante(id, soldee, BON_2, DEUXIEME)).isInstanceOf(ReceptionDejaCommencee.class);
    }

    @Test
    void doitRefuserUneReceptionSuivanteDUnReliquatSolde() {
        // Arrange
        Reception reliquatSolde = partielle();
        reliquatSolde.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(3));
        ReceptionId id = new ReceptionId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> Reception.commencerSuivante(id, reliquatSolde, BON_2, DEUXIEME))
                .isInstanceOf(ReceptionDejaCommencee.class);
    }

    @Test
    void doitNumeroterLaDemandeDeRemboursementDUneReceptionSuivanteParSonRang() {
        // Arrange
        Reception precedente = partielle();
        Reception suivante = Reception.commencerSuivante(new ReceptionId(UUID.randomUUID()), precedente, BON_2, DEUXIEME);
        suivante.constater(LAIT, ReceptionFabrique.nonConforme("0.5", "0.25"), ReceptionFabrique.par(0));

        // Act
        Attestation attestation = suivante.attester(ReceptionFabrique.par(1));

        // Assert
        String commande = precedente.entete().origine().numero().valeur();
        assertThat(attestation.demande()).hasValueSatisfying(demande -> {
            assertThat(demande.numero().valeur()).isEqualTo("R" + commande.substring(1) + "-2");
            assertThat(demande.montant()).isEqualByComparingTo("5.35");
        });
    }

    @Test
    void doitSolderLeReliquatAvecSonMotifSansToucherALAttestation() {
        // Arrange
        Reception reception = partielle();
        Optional<Acte> attestee = reception.suivi().attestee();

        // Act
        reception.solderReliquat(new MotifSoldeReliquat("  Produit discontinué  "), ReceptionFabrique.par(3));

        // Assert
        SoldeReliquat attendu = new SoldeReliquat(new MotifSoldeReliquat("Produit discontinué"),
                new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
        assertThat(reception.reliquat()).isEqualTo(Reliquat.SOLDE);
        assertThat(reception.suivi().solde()).contains(attendu);
        assertThat(reception.nouveauSolde()).contains(attendu);
        assertThat(reception.etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(reception.suivi().attestee()).isEqualTo(attestee);
        assertThat(reception.revision().version().numero()).isEqualTo(4);
    }

    @Test
    void doitRefuserDeSolderLeReliquatDUneReceptionEnCours() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        MotifSoldeReliquat motif = new MotifSoldeReliquat("Encore");

        // Act
        Throwable refus = catchThrowable(() -> enCours.solderReliquat(motif, ReceptionFabrique.par(0)));

        // Assert
        assertThat(refus).isInstanceOf(AucunReliquat.class).hasMessageContaining(AucunReliquat.CODE);
        assertThat(enCours.nouveauSolde()).isEmpty();
    }

    @Test
    void doitRefuserDeSolderDeuxFoisUnReliquat() {
        // Arrange
        Reception soldee = partielle();
        soldee.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(3));
        MotifSoldeReliquat motif = new MotifSoldeReliquat("Encore");

        // Act & Assert
        assertThatThrownBy(() -> soldee.solderReliquat(motif, ReceptionFabrique.par(4))).isInstanceOf(AucunReliquat.class);
    }

    @Test
    void doitRefuserDeSolderSurUneVersionDepassee() {
        // Arrange
        Reception reception = partielle();

        // Act
        Throwable refus = catchThrowable(() -> reception.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(2)));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(reception.reliquat()).isEqualTo(Reliquat.ATTENDU);
    }

    @Test
    void doitJoindreLaPhotoDUnArticleNonConforme() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(LAIT, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act
        PhotoNonConformite photo = reception.photographier(LAIT, deposee, Reception.PHOTOS_MAXIMUM - 1);

        // Assert
        PhotoAdmise admise = deposee.admise();
        assertThat(photo).isEqualTo(new PhotoNonConformite(deposee.id(), locataire, reception.id(), LAIT,
                new PhotoNonConformite.Fichier(FormatPhoto.PNG, admise.taille(), admise.empreinte()), deposee.par()));
        assertThat(reception.revision().version().numero()).isEqualTo(1);
    }

    @Test
    void doitRefuserLaPhotoDUnArticleConforme() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> reception.photographier(POULET, deposee, 0)).isInstanceOf(PhotoSansNonConformite.class)
                .hasMessageContaining(PhotoSansNonConformite.CODE);
    }

    @Test
    void doitRefuserLaPhotoDUnArticleNonConstate() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> reception.photographier(LAIT, deposee, 0)).isInstanceOf(PhotoSansNonConformite.class);
    }

    @Test
    void doitRefuserUnePhotoAuDelaDuPlafondDeTrois() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(LAIT, ReceptionFabrique.nonConforme("1", "0.5"), ReceptionFabrique.par(0));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> reception.photographier(LAIT, deposee, 3)).isInstanceOf(PlafondPhotos.class)
                .hasMessageContaining(PlafondPhotos.CODE);
    }

    @Test
    void doitRefuserLaPhotoDUneReceptionAttestee() {
        // Arrange
        Reception attestee = partielle();
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> attestee.photographier(LAIT, deposee, 0)).isInstanceOf(ReceptionAttesteeFigee.class);
    }

    @Test
    void doitRefuserLaPhotoDUnArticleNonAttendu() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        PhotoNonConformite.Deposee deposee = deposee();
        DenreeId inconnue = new DenreeId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> enCours.photographier(inconnue, deposee, 0)).isInstanceOf(LigneIntrouvable.class);
    }

    @Test
    void doitRefuserUnEnteteDeRangNonPositif() {
        // Arrange
        Reception.Entete entete = fabrique.commencer(fabrique.envoyee(locataire)).entete();

        // Act & Assert
        assertThatThrownBy(() -> new Reception.Entete(entete.origine(), entete.bon(), entete.articles(), entete.commencee(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitDonnerLeRangUnALaPremiereReception() {
        // Act
        Reception.Entete entete = fabrique.commencer(fabrique.envoyee(locataire)).entete();

        // Assert
        assertThat(entete.rang()).isOne();
    }

    static Stream<Arguments> suivisIncoherents() {
        ReceptionFabrique fabrique = new ReceptionFabrique();
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Reception.Suivi courant = fabrique.commencer(fabrique.envoyee(locataire)).suivi();
        Reception.Suivi atteste = partielle(fabrique, locataire).suivi();
        Optional<SoldeReliquat> solde = Optional.of(new SoldeReliquat(new MotifSoldeReliquat("Rupture"), DEUXIEME));
        Class<IllegalArgumentException> incoherent = IllegalArgumentException.class;
        return Stream.of(
                Arguments.of(suivi(courant, Reliquat.ATTENDU, Optional.empty()), incoherent),
                Arguments.of(suivi(atteste, Reliquat.SOLDE, Optional.empty()), incoherent),
                Arguments.of(suivi(atteste, Reliquat.ATTENDU, solde), incoherent),
                Arguments.of(suivi(atteste, null, Optional.empty()), NullPointerException.class),
                Arguments.of(suivi(atteste, Reliquat.AUCUN, null), NullPointerException.class));
    }

    private static ThrowingCallable suivi(Reception.Suivi modele, Reliquat reliquat, Optional<SoldeReliquat> solde) {
        return () -> new Reception.Suivi(modele.etat(), modele.revision(), modele.attestee(), modele.constats(), reliquat, solde);
    }

    @ParameterizedTest
    @MethodSource("suivisIncoherents")
    void doitRefuserUnSuiviAuReliquatIncoherent(ThrowingCallable construction, Class<? extends RuntimeException> refus) {
        // Act & Assert
        assertThatThrownBy(construction).isInstanceOf(refus);
    }

    @Test
    void doitGarderLeSoldeDUnSuiviAuReliquatSolde() {
        // Arrange
        Reception.Suivi atteste = partielle().suivi();
        Optional<SoldeReliquat> solde = Optional.of(new SoldeReliquat(new MotifSoldeReliquat("Rupture"), DEUXIEME));

        // Act
        Reception.Suivi suivi = new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(),
                Reliquat.SOLDE, solde);

        // Assert
        assertThat(suivi.solde()).isEqualTo(solde);
        assertThat(suivi.reliquat()).isEqualTo(Reliquat.SOLDE);
    }

    @Test
    void doitPorterLeLieuEtLeLotJusquALEntree() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        ArticleAttendu poulet = reception.entete().articles().stream().filter(article -> article.denree().equals(POULET)).findFirst()
                .orElseThrow();

        // Act
        Optional<EntreeRecue> entree = poulet.entree(ValeursReceptionCompleteTest.range("1"));

        // Assert
        assertThat(entree).hasValueSatisfying(recue -> {
            assertThat(recue.lieu()).contains(ValeursReceptionCompleteTest.CHAMBRE);
            assertThat(recue.lot()).contains(ReceptionFabrique.LOT);
            assertThat(recue.denree()).isEqualTo(POULET);
        });
        assertThat(List.of(reception.entete().articles().size())).containsExactly(2);
    }

    /** Constat d'un article remplacé par le produit donné, accepté. */
    private static ConstatArticle substitue(ProduitSubstitue produit) {
        return new ConstatArticle(new QuantiteRecue(BigDecimal.ONE), Optional.empty(),
                Optional.of(new Substitution(null, Optional.empty(), true, Optional.of(produit))), Optional.empty(), Optional.empty(),
                Optional.empty());
    }

    /** Le substitut, rapporté à une autre denrée. */
    private static ProduitSubstitue de(DenreeId denree) {
        ProduitSubstitue modele = ValeursReceptionCompleteTest.SUBSTITUT;
        return new ProduitSubstitue(denree, modele.nom(), modele.unite(), modele.article(), modele.conditionnement(),
                modele.prixConvenu());
    }

    @Test
    void doitRefuserUnSubstitutDUneAutreDenreeAttendue() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        ConstatArticle poulet = substitue(de(POULET));

        // Act
        Throwable refus = catchThrowable(() -> reception.constater(LAIT, poulet, ReceptionFabrique.par(0)));

        // Assert
        assertThat(refus).isInstanceOf(SubstitutDejaAttendu.class).hasMessage(SubstitutDejaAttendu.CODE);
        assertThat(reception.revision().version().numero()).isZero();
    }

    @Test
    void doitRefuserUnSubstitutDejaSubstitueAUnAutreArticle() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, substitue(ValeursReceptionCompleteTest.SUBSTITUT), ReceptionFabrique.par(0));
        ConstatArticle meme = substitue(ValeursReceptionCompleteTest.SUBSTITUT);

        // Act & Assert
        assertThatThrownBy(() -> reception.constater(LAIT, meme, ReceptionFabrique.par(1))).isInstanceOf(SubstitutDejaAttendu.class);
    }

    @Test
    void doitAdmettreUnSubstitutRessaisiSurLeMemeArticle() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(LAIT, substitue(ValeursReceptionCompleteTest.SUBSTITUT), ReceptionFabrique.par(0));

        // Act
        reception.constater(LAIT, substitue(ValeursReceptionCompleteTest.SUBSTITUT), ReceptionFabrique.par(1));

        // Assert
        assertThat(reception.revision().version().numero()).isEqualTo(2);
        assertThat(reception.suivi().constats()).hasSize(1);
    }

    @Test
    void doitAdmettreUnSubstitutDeLaMemeDenree() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));

        // Act
        reception.constater(POULET, substitue(de(POULET)), ReceptionFabrique.par(0));

        // Assert
        assertThat(reception.revision().version().numero()).isOne();
        assertThat(reception.suivi().constats()).hasSize(1);
    }
}

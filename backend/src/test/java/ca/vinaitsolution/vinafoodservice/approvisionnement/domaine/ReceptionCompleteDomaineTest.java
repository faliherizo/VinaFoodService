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
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

        // Act & Assert
        assertThatThrownBy(() -> reception.attester(ReceptionFabrique.par(2), true)).isInstanceOf(SansReliquat.class)
                .hasMessageContaining(SansReliquat.CODE);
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
    void doitRefuserUneReceptionSuivanteSansReliquatAttendu() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        Reception soldee = fabrique.commencer(fabrique.envoyee(locataire));
        soldee.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        soldee.constater(LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        soldee.attester(ReceptionFabrique.par(2));
        Reception reliquatSolde = partielle();
        reliquatSolde.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(3));
        ReceptionId id = new ReceptionId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> Reception.commencerSuivante(id, enCours, BON_2, DEUXIEME)).isInstanceOf(ReceptionDejaCommencee.class);
        assertThatThrownBy(() -> Reception.commencerSuivante(id, soldee, BON_2, DEUXIEME)).isInstanceOf(ReceptionDejaCommencee.class);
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
    void doitRefuserDeSolderUnReliquatQuiNEstPasAttendu() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        Reception soldee = partielle();
        soldee.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(3));
        MotifSoldeReliquat motif = new MotifSoldeReliquat("Encore");

        // Act & Assert
        assertThatThrownBy(() -> enCours.solderReliquat(motif, ReceptionFabrique.par(0))).isInstanceOf(AucunReliquat.class)
                .hasMessageContaining(AucunReliquat.CODE);
        assertThatThrownBy(() -> soldee.solderReliquat(motif, ReceptionFabrique.par(4))).isInstanceOf(AucunReliquat.class);
        assertThat(enCours.nouveauSolde()).isEmpty();
    }

    @Test
    void doitRefuserDeSolderSurUneVersionDepassee() {
        // Arrange
        Reception reception = partielle();

        // Act & Assert
        assertThatThrownBy(() -> reception.solderReliquat(new MotifSoldeReliquat("Rupture"), ReceptionFabrique.par(2)))
                .isInstanceOf(ModificationConcurrente.class);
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
    void doitRefuserLaPhotoDUnArticleSansNonConformite() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> reception.photographier(POULET, deposee, 0)).isInstanceOf(PhotoSansNonConformite.class)
                .hasMessageContaining(PhotoSansNonConformite.CODE);
        assertThatThrownBy(() -> reception.photographier(LAIT, deposee, 0)).isInstanceOf(PhotoSansNonConformite.class);
    }

    @Test
    void doitRefuserUnePhotoAuDelaDuPlafond() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(LAIT, ReceptionFabrique.nonConforme("1", "0.5"), ReceptionFabrique.par(0));
        PhotoNonConformite.Deposee deposee = deposee();

        // Act & Assert
        assertThatThrownBy(() -> reception.photographier(LAIT, deposee, Reception.PHOTOS_MAXIMUM)).isInstanceOf(PlafondPhotos.class)
                .hasMessageContaining(PlafondPhotos.CODE);
        assertThat(Reception.PHOTOS_MAXIMUM).isEqualTo(3);
    }

    @Test
    void doitRefuserLaPhotoDUneReceptionAttesteeOuDUnArticleNonAttendu() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        Reception attestee = partielle();
        PhotoNonConformite.Deposee deposee = deposee();
        DenreeId inconnue = new DenreeId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> attestee.photographier(LAIT, deposee, 0)).isInstanceOf(ReceptionAttesteeFigee.class);
        assertThatThrownBy(() -> enCours.photographier(inconnue, deposee, 0)).isInstanceOf(LigneIntrouvable.class);
    }

    @Test
    void doitRefuserUnEnteteDeRangNonPositif() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        Reception.Entete entete = reception.entete();

        // Act & Assert
        assertThatThrownBy(() -> new Reception.Entete(entete.origine(), entete.bon(), entete.articles(), entete.commencee(), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new Reception.Entete(entete.origine(), entete.bon(), entete.articles(), entete.commencee(), 1).rang()).isOne();
        assertThat(entete.rang()).isOne();
    }

    @Test
    void doitRefuserUnSuiviAuReliquatIncoherent() {
        // Arrange
        Reception enCours = fabrique.commencer(fabrique.envoyee(locataire));
        Reception attestee = partielle();
        Reception.Suivi courant = enCours.suivi();
        Reception.Suivi atteste = attestee.suivi();
        Optional<SoldeReliquat> solde = Optional.of(new SoldeReliquat(new MotifSoldeReliquat("Rupture"), DEUXIEME));

        // Act & Assert
        assertThatThrownBy(() -> new Reception.Suivi(courant.etat(), courant.revision(), courant.attestee(), courant.constats(),
                Reliquat.ATTENDU, Optional.empty())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(),
                Reliquat.SOLDE, Optional.empty())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(),
                Reliquat.ATTENDU, solde)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(),
                null, Optional.empty())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(),
                Reliquat.AUCUN, null)).isInstanceOf(NullPointerException.class);
        assertThat(new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(), Reliquat.SOLDE, solde)
                .solde()).isEqualTo(solde);
        assertThat(new Reception.Suivi(atteste.etat(), atteste.revision(), atteste.attestee(), atteste.constats(), Reliquat.AUCUN,
                Optional.empty()).reliquat()).isEqualTo(Reliquat.AUCUN);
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

        // Act & Assert
        assertThatThrownBy(() -> reception.constater(LAIT, poulet, ReceptionFabrique.par(0)))
                .isInstanceOf(SubstitutDejaAttendu.class).hasMessage(SubstitutDejaAttendu.CODE);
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
    void doitAdmettreUnSubstitutDeLaMemeDenreeOuRessaisiSurLeMemeArticle() {
        // Arrange
        Reception reception = fabrique.commencer(fabrique.envoyee(locataire));
        reception.constater(LAIT, substitue(ValeursReceptionCompleteTest.SUBSTITUT), ReceptionFabrique.par(0));
        reception.constater(POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));

        // Act
        reception.constater(LAIT, substitue(ValeursReceptionCompleteTest.SUBSTITUT), ReceptionFabrique.par(2));
        reception.constater(POULET, substitue(de(POULET)), ReceptionFabrique.par(3));

        // Assert
        assertThat(reception.revision().version().numero()).isEqualTo(4);
        assertThat(reception.suivi().constats()).hasSize(2);
    }
}

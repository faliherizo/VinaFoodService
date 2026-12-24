package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.AucunReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoSansNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PlafondPhotos;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SansReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EcartSubstitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroDemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valeurs de la réception complète (VF-91 ; ADR 0203) : lieu, substitut, écart, motif du solde, numéro, état de la liste, photo. */
class ValeursReceptionCompleteTest {

    static final LieuStockageId CHAMBRE = new LieuStockageId(new UUID(9, 1));
    static final DenreeId LAIT_3 = new DenreeId(new UUID(0, 3));
    static final UniteId LITRE = new UniteId(new UUID(1, 2));
    static final ArticleId ARTICLE_3 = new ArticleId(new UUID(2, 3));
    static final ProduitSubstitue SUBSTITUT = new ProduitSubstitue(LAIT_3, "Lait 3,25 %", LITRE, ARTICLE_3,
            new Conditionnement("N-12", "Caisse de 12", new BigDecimal("12")), new BigDecimal("19.20"));
    /** Lait commandé : 1 caisse de 16 l à 21,40 $. */
    static final ArticleAttendu LAIT = new ArticleAttendu(CommandeFabrique.LAIT, "Lait 2 %", new UniteId(new UUID(1, 1)),
            new BigDecimal("16"), new ArticleAttendu.Commande(BigDecimal.ONE, new BigDecimal("21.40")));

    /** Constat conforme rangé à la chambre, avec péremption et lot. */
    static ConstatArticle range(String livree) {
        return new ConstatArticle(new QuantiteRecue(new BigDecimal(livree)), Optional.empty(), Optional.empty(),
                Optional.of(ReceptionFabrique.LIVRAISON.plusDays(5)), Optional.of(ReceptionFabrique.LOT), Optional.of(CHAMBRE));
    }

    private static ConstatArticle substitue(Substitution substitution, Optional<Retour> retour) {
        return new ConstatArticle(new QuantiteRecue(BigDecimal.ONE), retour, Optional.of(substitution), Optional.empty(),
                Optional.empty(), Optional.empty());
    }

    private static String code(Runnable action) {
        try {
            action.run();
        } catch (ValidationEchouee refus) {
            return refus.erreurs().getFirst().champ() + " " + refus.erreurs().getFirst().code();
        }
        return "admis";
    }

    @Test
    void doitExigerUnePeremptionOuUnLotPourRangerAUnLieu() {
        // Arrange
        QuantiteRecue un = new QuantiteRecue(BigDecimal.ONE);
        Optional<LocalDate> peremption = Optional.of(ReceptionFabrique.LIVRAISON);

        // Act & Assert
        assertThat(code(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(CHAMBRE)))).isEqualTo(ConstatArticle.CHAMP_LIEU + " " + ConstatArticle.LIEU_SANS_LOT);
        assertThat(code(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), peremption, Optional.empty(),
                Optional.of(CHAMBRE)))).isEqualTo("admis");
        assertThat(code(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(ReceptionFabrique.LOT), Optional.of(CHAMBRE)))).isEqualTo("admis");
        assertThat(ConstatArticle.CHAMP_LIEU).isEqualTo("lieuStockageId");
        assertThat(ConstatArticle.LIEU_SANS_LOT).isEqualTo("approvisionnement.reception.lieu-sans-lot");
        assertThatThrownBy(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitFaireEntrerUnSubstitutAccepteSousSaPropreIdentite() {
        // Arrange
        ConstatArticle constat = new ConstatArticle(new QuantiteRecue(new BigDecimal("2")), Optional.empty(),
                Optional.of(new Substitution(null, Optional.empty(), true, Optional.of(SUBSTITUT))), Optional.empty(),
                Optional.of(ReceptionFabrique.LOT), Optional.of(CHAMBRE));

        // Act
        EntreeRecue entree = LAIT.entree(constat).orElseThrow();

        // Assert
        assertThat(entree.denree()).isEqualTo(LAIT_3);
        assertThat(entree.quantite().unite()).isEqualTo(LITRE);
        assertThat(entree.quantite().valeur()).isEqualByComparingTo("24");
        assertThat(entree.coutUnitaire()).isEqualByComparingTo("1.600000");
        assertThat(entree.lieu()).contains(CHAMBRE);
        assertThat(constat.substitutGarde()).contains(SUBSTITUT);
    }

    @Test
    void doitGarderLaDenreeCommandeePourUneSubstitutionDecriteSeulement() {
        // Arrange
        ConstatArticle constat = substitue(new Substitution("Lait 1 %", Optional.of(new BigDecimal("20")), true), Optional.empty());

        // Act
        EntreeRecue entree = LAIT.entree(constat).orElseThrow();

        // Assert
        assertThat(entree.denree()).isEqualTo(CommandeFabrique.LAIT);
        assertThat(entree.quantite().valeur()).isEqualByComparingTo("16");
        assertThat(entree.coutUnitaire()).isEqualByComparingTo("1.25");
        assertThat(LAIT.ecartSubstitution(constat)).isEmpty();
        assertThat(LAIT.ecartSubstitution(ReceptionFabrique.conforme("1"))).isEmpty();
        assertThat(constat.substitutGarde()).isEmpty();
    }

    @Test
    void doitNeRienGarderDUnSubstitutRefuse() {
        // Arrange
        Optional<Retour> toutRendu = Optional.of(new Retour(ReceptionFabrique.QUALITE, new QuantiteRecue(BigDecimal.ONE)));
        ConstatArticle constat = substitue(new Substitution(null, Optional.empty(), false, Optional.of(SUBSTITUT)), toutRendu);

        // Act
        Optional<EntreeRecue> entree = LAIT.entree(constat);

        // Assert
        assertThat(entree).isEmpty();
        assertThat(constat.substitutGarde()).isEmpty();
        assertThat(LAIT.retour(constat)).hasValueSatisfying(retour -> assertThat(retour.prix()).isEqualByComparingTo("19.20"));
    }

    @Test
    void doitPublierLEcartDePrixEtLesFacteursDuSubstitut() {
        // Arrange
        ConstatArticle constat = substitue(new Substitution(null, Optional.empty(), true, Optional.of(SUBSTITUT)), Optional.empty());

        // Act
        EcartSubstitution ecart = LAIT.ecartSubstitution(constat).orElseThrow();

        // Assert
        assertThat(ecart).isEqualTo(new EcartSubstitution(new BigDecimal("21.40"), new BigDecimal("19.20"), new BigDecimal("-2.20"),
                new BigDecimal("16"), new BigDecimal("12"), new BigDecimal("1.337500"), new BigDecimal("1.600000")));
    }

    @Test
    void doitPrendreLePrixSaisiPuisLePrixDuSubstitutPuisLePrixCommande() {
        // Arrange
        Substitution saisie = new Substitution(null, Optional.of(new BigDecimal("18")), true, Optional.of(SUBSTITUT));
        Substitution convenue = new Substitution(null, Optional.empty(), true, Optional.of(SUBSTITUT));
        Substitution decrite = new Substitution("Autre", Optional.empty(), true);
        BigDecimal commande = new BigDecimal("21.40");

        // Act & Assert
        assertThat(saisie.prixEffectif(commande)).isEqualByComparingTo("18");
        assertThat(convenue.prixEffectif(commande)).isEqualByComparingTo("19.20");
        assertThat(decrite.prixEffectif(commande)).isEqualByComparingTo("21.40");
        assertThat(substitue(convenue, Optional.empty()).prixEffectif(commande)).isEqualByComparingTo("19.20");
        assertThat(ReceptionFabrique.conforme("1").prixEffectif(commande)).isEqualByComparingTo("21.40");
    }

    @Test
    void doitDecrireUnSubstitutParSonNomEtSonFormatTronques() {
        // Arrange
        ProduitSubstitue long_ = new ProduitSubstitue(LAIT_3, "L".repeat(195), LITRE, ARTICLE_3,
                new Conditionnement("N-12", "Caisse de 12", BigDecimal.TEN), BigDecimal.ONE);

        // Act
        Substitution decrite = new Substitution("  ", Optional.empty(), true, Optional.of(SUBSTITUT));
        Substitution tronquee = new Substitution(null, Optional.empty(), true, Optional.of(long_));
        Substitution saisie = new Substitution(" Lait entier ", Optional.empty(), true, Optional.of(SUBSTITUT));

        // Assert
        assertThat(decrite.description()).isEqualTo("Lait 3,25 % — Caisse de 12");
        assertThat(tronquee.description()).hasSize(Substitution.DESCRIPTION_MAXIMUM).startsWith("L".repeat(195) + " — ");
        assertThat(saisie.description()).isEqualTo("Lait entier");
        assertThat(code(() -> new Substitution(null, Optional.empty(), true))).isEqualTo("substitution.description "
                + Substitution.DESCRIPTION_INVALIDE);
        assertThatThrownBy(() -> new Substitution("x", Optional.empty(), true, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitFigerLeProduitDUneOffreDuFournisseur() {
        // Arrange
        OffreFournisseur offre = new OffreFournisseur(ARTICLE_3, LAIT_3, new Conditionnement("N-12", "Caisse de 12", new BigDecimal("12")),
                new BigDecimal("19.20"));

        // Act
        ProduitSubstitue produit = ProduitSubstitue.de(offre, "Lait 3,25 %", LITRE);

        // Assert
        assertThat(produit).isEqualTo(SUBSTITUT);
        assertThat(produit.facteur()).isEqualByComparingTo("12");
        assertThat(produit.unitaire(new BigDecimal("18"))).isEqualByComparingTo("1.5");
        assertThat(produit.description()).isEqualTo("Lait 3,25 % — Caisse de 12");
    }

    @Test
    void doitRefuserUnProduitSubstitueIncomplet() {
        // Arrange
        Conditionnement caisse = SUBSTITUT.conditionnement();

        // Act & Assert
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, caisse, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, caisse, new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(null, "n", LITRE, ARTICLE_3, caisse, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, null, LITRE, ARTICLE_3, caisse, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, "n", null, ARTICLE_3, caisse, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, null, caisse, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, null, BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class);
        assertThat(new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, caisse, new BigDecimal("0.01")).prixConvenu())
                .isEqualByComparingTo("0.01");
    }

    @Test
    void doitRefuserUnEcartIncomplet() {
        // Arrange
        BigDecimal un = BigDecimal.ONE;

        // Act & Assert
        assertThatThrownBy(() -> new EcartSubstitution(null, un, un, un, un, un, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, null, un, un, un, un, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, un, null, un, un, un, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, un, un, null, un, un, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, un, un, un, null, un, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, un, un, un, un, null, un)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EcartSubstitution(un, un, un, un, un, un, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitCalculerLaQuantiteRestanteEtLAttenteDUnReliquat() {
        // Act & Assert
        assertThat(LAIT.restante(ReceptionFabrique.conforme("0.4"))).isEqualByComparingTo("0.6");
        assertThat(LAIT.restante(ReceptionFabrique.conforme("1"))).isEqualByComparingTo("0");
        assertThat(LAIT.restante(ReceptionFabrique.conforme("3"))).isEqualByComparingTo("0");
        assertThat(LAIT.restante(ReceptionFabrique.nonConforme("1", "1"))).isEqualByComparingTo("0");
        assertThat(LAIT.attendant(new BigDecimal("0.6"))).isEqualTo(new ArticleAttendu(LAIT.denree(), LAIT.nom(), LAIT.unite(),
                LAIT.facteur(), new ArticleAttendu.Commande(new BigDecimal("0.6"), new BigDecimal("21.40"))));
    }

    @Test
    void doitRetirerLesEspacesDuMotifDuSoldeEtEnBornerLaLongueur() {
        // Act & Assert
        assertThat(new MotifSoldeReliquat("  Rupture  ").valeur()).isEqualTo("Rupture");
        assertThat(new MotifSoldeReliquat("x".repeat(MotifSoldeReliquat.MAXIMUM)).valeur()).hasSize(500);
        assertThat(new MotifSoldeReliquat(" " + "x".repeat(MotifSoldeReliquat.MAXIMUM) + " ").valeur()).hasSize(500);
        assertThat(code(() -> new MotifSoldeReliquat(null))).isEqualTo("motif " + MotifSoldeReliquat.INVALIDE);
        assertThat(code(() -> new MotifSoldeReliquat("   "))).isEqualTo("motif " + MotifSoldeReliquat.INVALIDE);
        assertThat(code(() -> new MotifSoldeReliquat("x".repeat(501)))).isEqualTo("motif " + MotifSoldeReliquat.INVALIDE);
        assertThat(MotifSoldeReliquat.CHAMP).isEqualTo("motif");
        assertThat(MotifSoldeReliquat.INVALIDE).isEqualTo("approvisionnement.reception.motif-solde-invalide");
    }

    @Test
    void doitNumeroterLaDemandeDeRemboursementSelonLeRang() {
        // Arrange
        NumeroCommandeFournisseur commande = NumeroCommandeFournisseur.de(2026, 142);

        // Act & Assert
        assertThat(NumeroDemandeRemboursement.de(commande).valeur()).isEqualTo("R-2026-0142");
        assertThat(NumeroDemandeRemboursement.de(commande, 1).valeur()).isEqualTo("R-2026-0142");
        assertThat(NumeroDemandeRemboursement.de(commande, 2).valeur()).isEqualTo("R-2026-0142-2");
        assertThat(NumeroDemandeRemboursement.de(commande, 12).valeur()).isEqualTo("R-2026-0142-12");
        assertThatThrownBy(() -> new NumeroDemandeRemboursement("R-2026-0142-1234")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NumeroDemandeRemboursement("R-2026-0142-")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"EN_COURS,AUCUN,EN_COURS", "ATTESTEE,AUCUN,ATTESTEE", "ATTESTEE,ATTENDU,RELIQUAT_ATTENDU",
        "ATTESTEE,SOLDE,RELIQUAT_SOLDE"})
    void doitDonnerLEtatDeLaCommandeDApresSaDerniereReception(EtatReception etat, Reliquat reliquat, EtatReceptionCommande attendu) {
        // Act
        EtatReceptionCommande obtenu = EtatReceptionCommande.de(etat, reliquat);

        // Assert
        assertThat(obtenu).isEqualTo(attendu);
    }

    @Test
    void doitRefuserDesValeursIncompletes() {
        // Arrange
        Acte acte = new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE);
        PhotoAdmise admise = new PhotoAdmise(FormatPhoto.PNG, new byte[] {1}, "e");
        PhotoId photo = new PhotoId(UUID.randomUUID());
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReceptionId reception = new ReceptionId(UUID.randomUUID());
        PhotoNonConformite.Fichier fichier = new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, "e");
        MotifSoldeReliquat motif = new MotifSoldeReliquat("m");

        // Act & Assert
        assertThatThrownBy(() -> new LieuStockageId(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoId(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SoldeReliquat(null, acte)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SoldeReliquat(motif, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Deposee(null, admise, acte)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Deposee(photo, null, acte)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Deposee(photo, admise, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Fichier(null, 1, "e")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite.Fichier(FormatPhoto.PNG, 0, "e")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(null, locataire, reception, LAIT_3, fichier, acte))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(photo, null, reception, LAIT_3, fichier, acte))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(photo, locataire, null, LAIT_3, fichier, acte))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(photo, locataire, reception, null, fichier, acte))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(photo, locataire, reception, LAIT_3, null, acte))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoNonConformite(photo, locataire, reception, LAIT_3, fichier, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EntreeRecue(LAIT_3, new EntreeRecue.Quantite(BigDecimal.ONE, LITRE), BigDecimal.ONE,
                Optional.empty(), Optional.empty(), null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ReceptionAttestee.Entree(UUID.randomUUID(), BigDecimal.ONE, UUID.randomUUID(), BigDecimal.ONE,
                Optional.empty(), Optional.empty(), null)).isInstanceOf(NullPointerException.class);
        assertThat(new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, "e").taille()).isOne();
    }

    @Test
    void doitNommerLesRefusParDesCodesStables() {
        // Act & Assert
        assertThat(new SansReliquat().code()).isEqualTo("approvisionnement.reception.sans-reliquat");
        assertThat(new AucunReliquat().code()).isEqualTo("approvisionnement.reception.aucun-reliquat");
        assertThat(new PhotoSansNonConformite().code()).isEqualTo("approvisionnement.reception.photo-sans-non-conformite");
        assertThat(new PlafondPhotos().code()).isEqualTo("approvisionnement.reception.plafond-photos");
        assertThat(new PhotoIntrouvable().code()).isEqualTo("approvisionnement.reception.photo-introuvable");
    }
}

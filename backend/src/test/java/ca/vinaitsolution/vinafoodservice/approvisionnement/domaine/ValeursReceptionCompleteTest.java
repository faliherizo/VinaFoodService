package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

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
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvancementReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EcartSubstitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EntreeRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroDemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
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
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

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
    void doitRefuserUnLieuSansPeremptionNiLot() {
        // Arrange
        QuantiteRecue un = new QuantiteRecue(BigDecimal.ONE);

        // Act
        String code = code(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(CHAMBRE)));

        // Assert
        assertThat(code).isEqualTo("lieuStockageId approvisionnement.reception.lieu-sans-lot");
    }

    static Stream<Arguments> lotsIdentifiables() {
        return Stream.of(Arguments.of(Optional.of(ReceptionFabrique.LIVRAISON), Optional.empty()),
                Arguments.of(Optional.empty(), Optional.of(ReceptionFabrique.LOT)));
    }

    @ParameterizedTest
    @MethodSource("lotsIdentifiables")
    void doitRangerAUnLieuUnLotIdentifiableParSaPeremptionOuSonNumero(Optional<LocalDate> peremption, Optional<NumeroLotFournisseur> lot) {
        // Arrange
        QuantiteRecue un = new QuantiteRecue(BigDecimal.ONE);

        // Act
        String code = code(() -> new ConstatArticle(un, Optional.empty(), Optional.empty(), peremption, lot, Optional.of(CHAMBRE)));

        // Assert
        assertThat(code).isEqualTo("admis");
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

    static Stream<Arguments> prixEffectifs() {
        Substitution convenue = new Substitution(null, Optional.empty(), true, Optional.of(SUBSTITUT));
        return Stream.of(
                Arguments.of((UnaryOperator<BigDecimal>) new Substitution(null, Optional.of(new BigDecimal("18")), true,
                        Optional.of(SUBSTITUT))::prixEffectif, "18"),
                Arguments.of((UnaryOperator<BigDecimal>) convenue::prixEffectif, "19.20"),
                Arguments.of((UnaryOperator<BigDecimal>) new Substitution("Autre", Optional.empty(), true)::prixEffectif, "21.40"),
                Arguments.of((UnaryOperator<BigDecimal>) substitue(convenue, Optional.empty())::prixEffectif, "19.20"),
                Arguments.of((UnaryOperator<BigDecimal>) ReceptionFabrique.conforme("1")::prixEffectif, "21.40"));
    }

    @ParameterizedTest
    @MethodSource("prixEffectifs")
    void doitPrendreLePrixSaisiPuisLePrixDuSubstitutPuisLePrixCommande(UnaryOperator<BigDecimal> prixEffectif, String attendu) {
        // Arrange
        BigDecimal commande = new BigDecimal("21.40");

        // Act
        BigDecimal prix = prixEffectif.apply(commande);

        // Assert
        assertThat(prix).isEqualByComparingTo(attendu);
    }

    @Test
    void doitDecrireUnSubstitutParSonNomEtSonFormat() {
        // Act
        Substitution decrite = new Substitution("  ", Optional.empty(), true, Optional.of(SUBSTITUT));

        // Assert
        assertThat(decrite.description()).isEqualTo("Lait 3,25 % — Caisse de 12");
    }

    @Test
    void doitTronquerLaDescriptionDUnSubstitutAuNomLong() {
        // Arrange
        ProduitSubstitue long_ = new ProduitSubstitue(LAIT_3, "L".repeat(195), LITRE, ARTICLE_3,
                new Conditionnement("N-12", "Caisse de 12", BigDecimal.TEN), BigDecimal.ONE);

        // Act
        Substitution tronquee = new Substitution(null, Optional.empty(), true, Optional.of(long_));

        // Assert
        assertThat(tronquee.description()).hasSize(Substitution.DESCRIPTION_MAXIMUM).startsWith("L".repeat(195) + " — ");
    }

    @Test
    void doitGarderLaDescriptionSaisieDUnSubstitut() {
        // Act
        Substitution saisie = new Substitution(" Lait entier ", Optional.empty(), true, Optional.of(SUBSTITUT));

        // Assert
        assertThat(saisie.description()).isEqualTo("Lait entier");
    }

    @Test
    void doitRefuserUneSubstitutionSansDescriptionNiProduit() {
        // Act
        String code = code(() -> new Substitution(null, Optional.empty(), true));

        // Assert
        assertThat(code).isEqualTo("substitution.description " + Substitution.DESCRIPTION_INVALIDE);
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
    void doitAdmettreUnSubstitutAuPrixMinimal() {
        // Act
        ProduitSubstitue produit = new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, SUBSTITUT.conditionnement(), new BigDecimal("0.01"));

        // Assert
        assertThat(produit.prixConvenu()).isEqualByComparingTo("0.01");
    }

    static Stream<Arguments> restantes() {
        return Stream.of(Arguments.of(ReceptionFabrique.conforme("0.4"), "0.6"), Arguments.of(ReceptionFabrique.conforme("1"), "0"),
                Arguments.of(ReceptionFabrique.conforme("3"), "0"), Arguments.of(ReceptionFabrique.nonConforme("1", "1"), "0"));
    }

    @ParameterizedTest
    @MethodSource("restantes")
    void doitCalculerLaQuantiteRestanteDUnArticle(ConstatArticle constat, String attendue) {
        // Act
        BigDecimal restante = LAIT.restante(constat);

        // Assert
        assertThat(restante).isEqualByComparingTo(attendue);
    }

    @Test
    void doitAttendreLeReliquatDUnArticleAuPrixCommande() {
        // Act
        ArticleAttendu attendu = LAIT.attendant(new BigDecimal("0.6"));

        // Assert
        assertThat(attendu).isEqualTo(new ArticleAttendu(LAIT.denree(), LAIT.nom(), LAIT.unite(), LAIT.facteur(),
                new ArticleAttendu.Commande(new BigDecimal("0.6"), new BigDecimal("21.40"))));
    }

    static Stream<Arguments> motifs() {
        String maximal = "x".repeat(MotifSoldeReliquat.MAXIMUM);
        return Stream.of(Arguments.of("  Rupture  ", "Rupture"), Arguments.of(maximal, maximal), Arguments.of(" " + maximal + " ", maximal));
    }

    @ParameterizedTest
    @MethodSource("motifs")
    void doitRetirerLesEspacesDuMotifDuSolde(String saisi, String attendu) {
        // Act
        MotifSoldeReliquat motif = new MotifSoldeReliquat(saisi);

        // Assert
        assertThat(motif.valeur()).isEqualTo(attendu);
    }

    static Stream<String> motifsInvalides() {
        return Stream.of(null, "   ", "x".repeat(MotifSoldeReliquat.MAXIMUM + 1));
    }

    @ParameterizedTest
    @MethodSource("motifsInvalides")
    void doitRefuserUnMotifDeSoldeVideOuTropLong(String saisi) {
        // Act
        String code = code(() -> new MotifSoldeReliquat(saisi));

        // Assert
        assertThat(code).isEqualTo("motif approvisionnement.reception.motif-solde-invalide");
    }

    @Test
    void doitBornerLeMotifDuSoldeA500Caracteres() {
        // Act
        int maximum = MotifSoldeReliquat.MAXIMUM;

        // Assert
        assertThat(maximum).isEqualTo(500);
    }

    @Test
    void doitNumeroterLaPremiereDemandeDeRemboursementSansRang() {
        // Arrange
        NumeroCommandeFournisseur commande = NumeroCommandeFournisseur.de(2026, 142);

        // Act
        NumeroDemandeRemboursement numero = NumeroDemandeRemboursement.de(commande);

        // Assert
        assertThat(numero.valeur()).isEqualTo("R-2026-0142");
    }

    @ParameterizedTest
    @CsvSource({"1, R-2026-0142", "2, R-2026-0142-2", "12, R-2026-0142-12"})
    void doitNumeroterLaDemandeDeRemboursementSelonLeRang(int rang, String attendu) {
        // Arrange
        NumeroCommandeFournisseur commande = NumeroCommandeFournisseur.de(2026, 142);

        // Act
        NumeroDemandeRemboursement numero = NumeroDemandeRemboursement.de(commande, rang);

        // Assert
        assertThat(numero.valeur()).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(strings = {"R-2026-0142-1234", "R-2026-0142-"})
    void doitRefuserUnNumeroDeDemandeMalForme(String numero) {
        // Act & Assert
        assertThatThrownBy(() -> new NumeroDemandeRemboursement(numero)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"EN_COURS,AUCUN,EN_COURS", "ATTESTEE,AUCUN,ATTESTEE", "ATTESTEE,ATTENDU,RELIQUAT_ATTENDU",
        "ATTESTEE,SOLDE,RELIQUAT_SOLDE"})
    void doitDonnerLEtatDeLaCommandeDApresSaDerniereReception(EtatReception etat, Reliquat reliquat, AvancementReception attendu) {
        // Act
        AvancementReception obtenu = AvancementReception.de(etat, reliquat);

        // Assert
        assertThat(obtenu).isEqualTo(attendu);
    }

    static Stream<Arguments> substitutionsIncompletes() {
        Conditionnement caisse = SUBSTITUT.conditionnement();
        BigDecimal un = BigDecimal.ONE;
        Class<NullPointerException> nul = NullPointerException.class;
        Class<IllegalArgumentException> invalide = IllegalArgumentException.class;
        return Stream.of(
                incomplete(() -> new ConstatArticle(new QuantiteRecue(un), Optional.empty(), Optional.empty(), Optional.empty(),
                        Optional.empty(), null), nul),
                incomplete(() -> new Substitution("x", Optional.empty(), true, null), nul),
                incomplete(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, caisse, BigDecimal.ZERO), invalide),
                incomplete(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, caisse, new BigDecimal("-1")), invalide),
                incomplete(() -> new ProduitSubstitue(null, "n", LITRE, ARTICLE_3, caisse, un), nul),
                incomplete(() -> new ProduitSubstitue(LAIT_3, null, LITRE, ARTICLE_3, caisse, un), nul),
                incomplete(() -> new ProduitSubstitue(LAIT_3, "n", null, ARTICLE_3, caisse, un), nul),
                incomplete(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, null, caisse, un), nul),
                incomplete(() -> new ProduitSubstitue(LAIT_3, "n", LITRE, ARTICLE_3, null, un), nul),
                incomplete(() -> new EcartSubstitution(null, un, un, un, un, un, un), nul),
                incomplete(() -> new EcartSubstitution(un, null, un, un, un, un, un), nul),
                incomplete(() -> new EcartSubstitution(un, un, null, un, un, un, un), nul),
                incomplete(() -> new EcartSubstitution(un, un, un, null, un, un, un), nul),
                incomplete(() -> new EcartSubstitution(un, un, un, un, null, un, un), nul),
                incomplete(() -> new EcartSubstitution(un, un, un, un, un, null, un), nul),
                incomplete(() -> new EcartSubstitution(un, un, un, un, un, un, null), nul),
                incomplete(() -> new EntreeRecue(LAIT_3, new EntreeRecue.Quantite(un, LITRE), un, Optional.empty(), Optional.empty(), null),
                        nul),
                incomplete(() -> new ReceptionAttestee.Entree(UUID.randomUUID(), un, UUID.randomUUID(), un, Optional.empty(),
                        Optional.empty(), null), nul));
    }

    static Stream<Arguments> photosEtSoldesIncomplets() {
        Acte acte = new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE);
        PhotoAdmise admise = new PhotoAdmise(FormatPhoto.PNG, new byte[] {1}, "e");
        PhotoId photo = new PhotoId(UUID.randomUUID());
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReceptionId reception = new ReceptionId(UUID.randomUUID());
        PhotoNonConformite.Fichier fichier = new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, "e");
        Class<NullPointerException> nul = NullPointerException.class;
        return Stream.of(
                incomplete(() -> new LieuStockageId(null), nul),
                incomplete(() -> new PhotoId(null), nul),
                incomplete(() -> new SoldeReliquat(null, acte), nul),
                incomplete(() -> new SoldeReliquat(new MotifSoldeReliquat("m"), null), nul),
                incomplete(() -> new PhotoNonConformite.Deposee(null, admise, acte), nul),
                incomplete(() -> new PhotoNonConformite.Deposee(photo, null, acte), nul),
                incomplete(() -> new PhotoNonConformite.Deposee(photo, admise, null), nul),
                incomplete(() -> new PhotoNonConformite.Fichier(null, 1, "e"), nul),
                incomplete(() -> new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, null), nul),
                incomplete(() -> new PhotoNonConformite.Fichier(FormatPhoto.PNG, 0, "e"), IllegalArgumentException.class),
                incomplete(() -> new PhotoNonConformite(null, locataire, reception, LAIT_3, fichier, acte), nul),
                incomplete(() -> new PhotoNonConformite(photo, null, reception, LAIT_3, fichier, acte), nul),
                incomplete(() -> new PhotoNonConformite(photo, locataire, null, LAIT_3, fichier, acte), nul),
                incomplete(() -> new PhotoNonConformite(photo, locataire, reception, null, fichier, acte), nul),
                incomplete(() -> new PhotoNonConformite(photo, locataire, reception, LAIT_3, null, acte), nul),
                incomplete(() -> new PhotoNonConformite(photo, locataire, reception, LAIT_3, fichier, null), nul));
    }

    private static Arguments incomplete(ThrowingCallable construction, Class<? extends RuntimeException> refus) {
        return Arguments.of(construction, refus);
    }

    @ParameterizedTest
    @MethodSource({"substitutionsIncompletes", "photosEtSoldesIncomplets"})
    void doitRefuserDesValeursIncompletes(ThrowingCallable construction, Class<? extends RuntimeException> refus) {
        // Act & Assert
        assertThatThrownBy(construction).isInstanceOf(refus);
    }

    @Test
    void doitGarderLaTailleDuFichierDUnePhoto() {
        // Act
        PhotoNonConformite.Fichier fichier = new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, "e");

        // Assert
        assertThat(fichier.taille()).isOne();
    }

    static Stream<Arguments> refus() {
        return Stream.of(Arguments.of(new SansReliquat(), "approvisionnement.reception.sans-reliquat"),
                Arguments.of(new AucunReliquat(), "approvisionnement.reception.aucun-reliquat"),
                Arguments.of(new PhotoSansNonConformite(), "approvisionnement.reception.photo-sans-non-conformite"),
                Arguments.of(new PlafondPhotos(), "approvisionnement.reception.plafond-photos"),
                Arguments.of(new PhotoIntrouvable(), "approvisionnement.reception.photo-introuvable"));
    }

    @ParameterizedTest
    @MethodSource("refus")
    void doitNommerLesRefusParDesCodesStables(ExceptionMetier refus, String attendu) {
        // Act
        String code = refus.code();

        // Assert
        assertThat(code).isEqualTo(attendu);
    }
}

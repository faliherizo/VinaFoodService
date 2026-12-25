package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.AdmissionPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvancementReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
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
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat de la réception complète (VF-91 ; ADR 0203), exécuté contre la doublure et contre PostgreSQL (LSP) : réception suivante et
 * ses articles attendus, reliquat et son solde sur la version lue, lieu et substitut du constat relus, état de la liste d'après la
 * dernière réception ; port des photos de non-conformité (compte par article, photo d'une commande, refus après l'attestation).
 */
public interface ReceptionCompleteRepositoryContrat {

    Reception.Bon BON_2 = new Reception.Bon(new BonLivraison("BL-2"), ReceptionFabrique.LIVRAISON.plusDays(1));
    Acte DEUXIEME = new Acte(CommandeFabrique.CHEF, Instant.parse("2026-12-08T10:00:00Z"));

    ReceptionRepository receptions();

    ReceptionLecture lecture();

    PhotosReceptionRepository photos();

    PhotosReceptionLecture lecturePhotos();

    CommandeRepository commandes();

    CommandeFabrique fabrique();

    /** Réception commencée d'une commande envoyée et enregistrée. */
    default Reception commencee(LocataireId locataire) {
        CommandeFournisseur commande = fabrique().commande(locataire);
        commandes().ajouter(commande);
        commande.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        commandes().enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ReceptionFabrique.ENVOYEE));
        commandes().enregistrer(commande, new VersionAgregat(1));
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions().ajouter(reception);
        return reception;
    }

    /** Poulet entier, lait à moitié ; attestée avec le reliquat attendu et enregistrée (version 3). */
    default Reception partielle(LocataireId locataire) {
        Reception reception = commencee(locataire);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2), true);
        receptions().enregistrer(reception, VersionAgregat.INITIALE);
        return reception;
    }

    private static CommandeId commande(Reception reception) {
        return reception.entete().origine().commande();
    }

    private static PhotoNonConformite.Deposee deposee() {
        return new PhotoNonConformite.Deposee(new PhotoId(UUID.randomUUID()), AdmissionPhoto.admettre(PhotosEssai.png()),
                new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
    }

    @Test
    default void doitRelireLeReliquatAttenduEtLEtatDeLaCommande() {
        // Arrange
        Reception reception = partielle(new LocataireId(UUID.randomUUID()));

        // Act
        Reception relue = receptions().charger(reception.locataire(), commande(reception)).orElseThrow();

        // Assert
        assertThat(relue.reliquat()).isEqualTo(Reliquat.ATTENDU);
        assertThat(relue.etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(relue.rang()).isOne();
        assertThat(lecture().etats(reception.locataire(), Set.of(commande(reception))))
                .containsExactly(Map.entry(commande(reception), AvancementReception.RELIQUAT_ATTENDU));
        ReceptionVue vue = lecture().reception(reception.locataire(), commande(reception)).orElseThrow();
        assertThat(vue.livraison().rang()).isOne();
        assertThat(vue.livraison().reliquat()).isEqualTo(Reliquat.ATTENDU);
        assertThat(vue.livraison().attendues()).isEmpty();
        assertThat(vue.livraison().precedentes()).isEmpty();
    }

    @Test
    default void doitFaireDeLaReceptionSuivanteLaDerniereDeLaCommande() {
        // Arrange
        Reception precedente = partielle(new LocataireId(UUID.randomUUID()));
        Reception relue = receptions().charger(precedente.locataire(), commande(precedente)).orElseThrow();
        Reception suivante = Reception.commencerSuivante(new ReceptionId(UUID.randomUUID()), relue, BON_2, DEUXIEME);

        // Act
        receptions().ajouter(suivante);

        // Assert
        Reception derniere = receptions().charger(precedente.locataire(), commande(precedente)).orElseThrow();
        assertThat(derniere).usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(suivante);
        assertThat(derniere.entete().articles()).singleElement().satisfies(article -> {
            assertThat(article.denree()).isEqualTo(CommandeFabrique.LAIT);
            assertThat(article.commande().quantite()).isEqualByComparingTo("0.5");
            assertThat(article.commande().prix()).isEqualByComparingTo("21.40");
        });
        assertThat(lecture().etats(precedente.locataire(), Set.of(commande(precedente))))
                .containsExactly(Map.entry(commande(precedente), AvancementReception.EN_COURS));
        ReceptionVue vue = lecture().reception(precedente.locataire(), commande(precedente)).orElseThrow();
        assertThat(vue.id()).isEqualTo(suivante.id().valeur());
        assertThat(vue.livraison().rang()).isEqualTo(2);
        assertThat(vue.livraison().attendues()).hasValueSatisfying(attendues -> assertThat(attendues).hasSize(1)
                .hasEntrySatisfying(CommandeFabrique.LAIT, quantite -> assertThat(quantite).isEqualByComparingTo("0.5")));
        assertThat(vue.livraison().precedentes()).singleElement().satisfies(lue -> {
            assertThat(lue.rang()).isOne();
            assertThat(lue.bon()).isEqualTo(new ReceptionVue.Bon("BL-1", ReceptionFabrique.LIVRAISON));
            assertThat(lue.attestee()).isEqualTo(precedente.suivi().attestee());
        });
    }

    @Test
    default void doitAttesterLaReceptionSuivanteSansToucherALaPrecedente() {
        // Arrange
        Reception precedente = partielle(new LocataireId(UUID.randomUUID()));
        Reception suivante = Reception.commencerSuivante(new ReceptionId(UUID.randomUUID()),
                receptions().charger(precedente.locataire(), commande(precedente)).orElseThrow(), BON_2, DEUXIEME);
        receptions().ajouter(suivante);
        suivante.constater(CommandeFabrique.LAIT, ReceptionFabrique.nonConforme("0.5", "0.5"), ReceptionFabrique.par(0));
        suivante.attester(ReceptionFabrique.par(1));

        // Act
        receptions().enregistrer(suivante, VersionAgregat.INITIALE);

        // Assert
        ReceptionVue vue = lecture().reception(precedente.locataire(), commande(precedente)).orElseThrow();
        assertThat(vue.suivi().etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(vue.remboursement()).hasValueSatisfying(demande -> assertThat(demande.numero()).endsWith("-2"));
        assertThat(vue.livraison().precedentes()).singleElement().satisfies(lue -> assertThat(lue.attestee()).isPresent());
        assertThat(lecture().etats(precedente.locataire(), Set.of(commande(precedente))))
                .containsExactly(Map.entry(commande(precedente), AvancementReception.ATTESTEE));
    }

    @Test
    default void doitSolderLeReliquatSurLaVersionLue() {
        // Arrange
        Reception partielle = partielle(new LocataireId(UUID.randomUUID()));
        Reception relue = receptions().charger(partielle.locataire(), commande(partielle)).orElseThrow();
        Reception perimee = receptions().charger(partielle.locataire(), commande(partielle)).orElseThrow();
        relue.solderReliquat(new MotifSoldeReliquat("Rupture chez le fournisseur"), ReceptionFabrique.par(3));
        perimee.solderReliquat(new MotifSoldeReliquat("Autre"), ReceptionFabrique.par(3));

        // Act
        receptions().enregistrer(relue, new VersionAgregat(3));

        // Assert
        Reception soldee = receptions().charger(partielle.locataire(), commande(partielle)).orElseThrow();
        assertThat(soldee.suivi()).usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .ignoringCollectionOrder().isEqualTo(relue.suivi());
        assertThat(soldee.nouveauSolde()).isEmpty();
        ReceptionVue vue = lecture().reception(partielle.locataire(), commande(partielle)).orElseThrow();
        assertThat(vue.livraison().reliquat()).isEqualTo(Reliquat.SOLDE);
        assertThat(vue.livraison().solde()).isEqualTo(relue.suivi().solde());
        assertThat(vue.suivi().version()).isEqualTo(4);
        assertThat(lecture().etats(partielle.locataire(), Set.of(commande(partielle))))
                .containsExactly(Map.entry(commande(partielle), AvancementReception.RELIQUAT_SOLDE));
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> receptions().enregistrer(perimee,
                new VersionAgregat(3)));
    }

    @Test
    default void doitRelireLeLieuEtLeProduitSubstitueDuConstat() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        ProduitSubstitue produit = new ProduitSubstitue(new DenreeId(UUID.randomUUID()), "Lait 3,25 %", new UniteId(UUID.randomUUID()),
                new ArticleId(UUID.randomUUID()), new Conditionnement("N-12", "Caisse de 12", new BigDecimal("12")),
                new BigDecimal("19.20"));
        ConstatArticle constat = new ConstatArticle(new QuantiteRecue(BigDecimal.ONE), Optional.empty(),
                Optional.of(new Substitution(null, Optional.empty(), true, Optional.of(produit))), Optional.empty(),
                Optional.of(ReceptionFabrique.LOT), Optional.of(new LieuStockageId(UUID.randomUUID())));
        reception.constater(CommandeFabrique.LAIT, constat, ReceptionFabrique.par(0));

        // Act
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Assert
        Reception relue = receptions().charger(reception.locataire(), commande(reception)).orElseThrow();
        assertThat(relue.suivi().constats()).singleElement().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(reception.suivi().constats().getFirst());
    }

    @Test
    default void doitCompterEtRetrouverLesPhotosDUnArticle() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);
        PhotoNonConformite premiere = reception.photographier(CommandeFabrique.LAIT, deposee(), 0);
        PhotoNonConformite seconde = reception.photographier(CommandeFabrique.LAIT, deposee(), 1);
        photos().ajouter(premiere);

        // Act
        photos().ajouter(seconde);

        // Assert
        assertThat(photos().nombre(reception.locataire(), reception.id(), CommandeFabrique.LAIT)).isEqualTo(2);
        assertThat(photos().nombre(reception.locataire(), reception.id(), CommandeFabrique.POULET)).isZero();
        assertThat(lecturePhotos().deLaCommande(reception.locataire(), commande(reception), premiere.id()))
                .contains(BinairePhotoVue.de(premiere));
        ReceptionVue vue = lecture().reception(reception.locataire(), commande(reception)).orElseThrow();
        assertThat(vue.photos()).extracting(photo -> photo.id()).containsExactlyInAnyOrder(premiere.id().valeur(), seconde.id().valeur());
        assertThat(vue.photos()).allSatisfy(photo -> {
            assertThat(photo.denree()).isEqualTo(CommandeFabrique.LAIT.valeur());
            assertThat(photo.typeMedia()).isEqualTo("image/png");
            assertThat(photo.taille()).isEqualTo(PhotosEssai.png().length);
            assertThat(photo.deposeeLe()).isEqualTo(ReceptionFabrique.RECUE);
        });
    }

    @Test
    default void doitTaireLaPhotoDUneAutreCommandeOuDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Reception reception = commencee(locataire);
        Reception autre = commencee(locataire);
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);
        PhotoNonConformite photo = reception.photographier(CommandeFabrique.LAIT, deposee(), 0);
        photos().ajouter(photo);

        // Act
        Optional<BinairePhotoVue> ailleurs = lecturePhotos().deLaCommande(locataire, commande(autre), photo.id());

        // Assert
        assertThat(ailleurs).isEmpty();
        assertThat(lecturePhotos().deLaCommande(new LocataireId(UUID.randomUUID()), commande(reception), photo.id())).isEmpty();
        assertThat(lecturePhotos().deLaCommande(locataire, commande(reception), new PhotoId(UUID.randomUUID()))).isEmpty();
        assertThat(photos().nombre(new LocataireId(UUID.randomUUID()), reception.id(), CommandeFabrique.LAIT)).isZero();
    }

    @Test
    default void doitRefuserLaPhotoDUneReceptionAttestee() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        PhotoNonConformite photo = reception.photographier(CommandeFabrique.LAIT, deposee(), 0);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        Throwable refus = catchThrowable(() -> photos().ajouter(photo));

        // Assert
        assertThat(refus).isInstanceOf(RuntimeException.class);
        assertThat(photos().nombre(reception.locataire(), reception.id(), CommandeFabrique.LAIT)).isZero();
    }
}

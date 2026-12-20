package ca.vinaitsolution.vinafoodservice.synchronisation.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.AnnonceAvisPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ArticlePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.CompteSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ConstatSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.OperationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.PaquetSiteReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur.SynchronisationMappeur;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ResultatOperationVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Validation du lot à la frontière et traduction des réponses de la synchronisation. */
class SynchronisationMappeurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur CHEF = new Acteur("chef");
    private static final Instant SAISIE = Instant.parse("2026-12-06T10:00:00Z");

    @Test
    void doitTraduireUnConstatNonConformeEtUnCompte() {
        // Arrange
        UUID motif = UUID.randomUUID();
        OperationSynchronisationDemande constat = new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                new ConstatSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), 2L, BigDecimal.TEN, false, motif, BigDecimal.ONE,
                        LocalDate.of(2026, 12, 20), "LOT-A1"), null).demande();
        OperationSynchronisationDemande compte = new Saisie(UUID.randomUUID(), "COMPTE_INVENTAIRE", SAISIE, null,
                new CompteSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), BigDecimal.TWO, null, null, null)).demande();

        // Act
        SynchroniserLotCommande commande = SynchronisationMappeur.commande(LOCATAIRE, new LotSynchronisationDemande(List.of(constat,
                compte)), CHEF);

        // Assert
        ReceptionsHorsLigne.Constat traduit = ((SynchroniserLotCommande.ConstatReception) commande.operations().getFirst().charge())
                .constat();
        assertThat(traduit.saisie().estConforme()).isFalse();
        assertThat(traduit.saisie().retour()).isEqualTo(new ReceptionsHorsLigne.Retour(Optional.of(motif), Optional.of(BigDecimal.ONE)));
        assertThat(traduit.saisie().peremption()).contains(LocalDate.of(2026, 12, 20));
        assertThat(traduit.saisie().lot()).contains("LOT-A1");
        ComptesHorsLigne.Compte compteTraduit = ((SynchroniserLotCommande.CompteInventaire) commande.operations().get(1).charge()).compte();
        assertThat(compteTraduit.quantite()).isEqualTo(new ComptesHorsLigne.Quantite(Optional.of(BigDecimal.TWO), Optional.empty(), false));
        assertThat(compteTraduit.luLe()).isEmpty();
    }

    @Test
    void doitTraduireUnConstatConformeSansRetour() {
        // Arrange
        OperationSynchronisationDemande constat = new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                new ConstatSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), 0L, null, null, UUID.randomUUID(), BigDecimal.ONE,
                        null, null), null).demande();

        // Act
        SynchroniserLotCommande commande = SynchronisationMappeur.commande(LOCATAIRE, new LotSynchronisationDemande(List.of(constat)),
                CHEF);

        // Assert
        ReceptionsHorsLigne.Saisie saisie = ((SynchroniserLotCommande.ConstatReception) commande.operations().getFirst().charge())
                .constat().saisie();
        assertThat(saisie.retour()).isEqualTo(ReceptionsHorsLigne.Retour.AUCUN);
        assertThat(saisie.livree()).isEmpty();
    }

    @Test
    void doitRefuserUnLotAbsentOuVide() {
        // Act
        List<String> absent = codes(null);

        // Assert
        assertThat(absent).containsExactly("operations:synchronisation.lot.vide");
        assertThat(codes(new LotSynchronisationDemande(null))).containsExactly("operations:synchronisation.lot.vide");
    }

    @Test
    void doitRefuserUnLotTropGrand() {
        // Arrange
        List<OperationSynchronisationDemande> operations = Collections.nCopies(SynchroniserLotCommande.OPERATIONS_MAX + 1, null);

        // Act
        List<String> codes = codes(new LotSynchronisationDemande(operations));

        // Assert
        assertThat(codes).containsExactly("operations:synchronisation.lot.trop-grand");
    }

    @Test
    void doitNommerChaqueChampRefuse() {
        // Arrange
        List<OperationSynchronisationDemande> operations = new ArrayList<>(Arrays.asList(
                null,
                new Saisie(null, "COMPTE_INVENTAIRE", null, null, null).demande(),
                new Saisie(UUID.randomUUID(), "INCONNU", SAISIE, null, null).demande(),
                new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                        new ConstatSynchronisationDemande(UUID.randomUUID(), null, 0L, null, null, null, null, null, null), null).demande(),
                new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                        new ConstatSynchronisationDemande(null, UUID.randomUUID(), 0L, null, null, null, null, null, null), null).demande(),
                new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                        new ConstatSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), null, null, null, null, null, null, null), null).demande(),
                new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE,
                        new ConstatSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), -1L, null, null, null, null, null, null), null).demande(),
                new Saisie(UUID.randomUUID(), "COMPTE_INVENTAIRE", SAISIE, null,
                        new CompteSynchronisationDemande(UUID.randomUUID(), null, null, null, null, null)).demande(),
                new Saisie(UUID.randomUUID(), "COMPTE_INVENTAIRE", SAISIE, null,
                        new CompteSynchronisationDemande(null, UUID.randomUUID(), null, null, null, null)).demande(),
                new Saisie(UUID.randomUUID(), "COMPTE_INVENTAIRE", SAISIE, null, null).demande(),
                new Saisie(UUID.randomUUID(), "COMPTE_INVENTAIRE", null, null,
                        new CompteSynchronisationDemande(UUID.randomUUID(), UUID.randomUUID(), null, null, null, null)).demande(),
                new Saisie(UUID.randomUUID(), "CONSTAT_RECEPTION", SAISIE, null, null).demande()));

        // Act
        List<String> codes = codes(new LotSynchronisationDemande(operations));

        // Assert
        assertThat(codes).containsExactly("operations[0]:synchronisation.operation.type-invalide",
                "operations[1].operationId:synchronisation.operation.cle-requise",
                "operations[1].saisieLe:synchronisation.operation.saisie-requise",
                "operations[1].compte:synchronisation.operation.reference-requise",
                "operations[2].type:synchronisation.operation.type-invalide",
                "operations[3].constat:synchronisation.operation.reference-requise",
                "operations[4].constat:synchronisation.operation.reference-requise",
                "operations[5].constat.versionLue:synchronisation.operation.version-invalide",
                "operations[6].constat.versionLue:synchronisation.operation.version-invalide",
                "operations[7].compte:synchronisation.operation.reference-requise",
                "operations[8].compte:synchronisation.operation.reference-requise",
                "operations[9].compte:synchronisation.operation.reference-requise",
                "operations[10].saisieLe:synchronisation.operation.saisie-requise",
                "operations[11].constat:synchronisation.operation.reference-requise");
    }

    @Test
    void doitTraduireLesResultats() {
        // Arrange
        UUID cle = UUID.randomUUID();
        List<ResultatOperationVue> resultats = List.of(ResultatOperationVue.appliquee(cle, Optional.of(4L)),
                ResultatOperationVue.conflit(cle, "commun.conflit.modification-concurrente", Optional.of(
                        new ResultatOperationVue.ConflitServeur(Optional.empty(), SAISIE))),
                ResultatOperationVue.doublon(cle), ResultatOperationVue.refusee(cle, "inventaire.prise.introuvable"));

        // Act
        LotSynchronisationReponse reponse = SynchronisationMappeur.reponse(resultats);

        // Assert
        assertThat(reponse.resultats()).extracting(resultat -> resultat.statut() + ":" + resultat.code() + ":" + resultat.version())
                .containsExactly("APPLIQUEE:null:4", "CONFLIT:commun.conflit.modification-concurrente:null", "DOUBLON:null:null",
                        "REFUSEE:inventaire.prise.introuvable:null");
        assertThat(reponse.resultats().get(1).conflit().auteur()).isNull();
        assertThat(reponse.resultats().get(1).conflit().modifieLe()).isEqualTo(SAISIE);
        assertThat(reponse.resultats().getFirst().conflit()).isNull();
    }

    @Test
    void doitTraduireLePaquet() {
        // Arrange
        UUID denree = UUID.randomUUID();
        PaquetSiteVue paquet = new PaquetSiteVue(new PaquetSiteVue.SiteTelecharge(UUID.randomUUID(), "Camp"),
                new PaquetSiteVue.Validite(SAISIE, SAISIE.plusSeconds(3600), 1),
                List.of(new ReceptionHorsLigneVue(UUID.randomUUID(), "C-1", new ReceptionHorsLigneVue.Bon("BL-1", LocalDate.of(2026, 12, 6)),
                        2, List.of(new ReceptionHorsLigneVue.ArticleHorsLigne(denree, "Poulet", "Caisse 18 kg", BigDecimal.TWO,
                        Optional.empty(), Optional.of(new ReceptionHorsLigneVue.AnnonceAvis("ASN-1", "SUBSTITUTION", BigDecimal.ONE,
                        Optional.of("LOT-7"), Optional.of(LocalDate.of(2027, 1, 15)), Optional.of("DN-9")))),
                        new ReceptionHorsLigneVue.ArticleHorsLigne(UUID.randomUUID(), "Lait", "Caisse 4 L", BigDecimal.ONE,
                        Optional.of(BigDecimal.ONE), Optional.of(new ReceptionHorsLigneVue.AnnonceAvis("ASN-1", "MANQUANT",
                        BigDecimal.ZERO, Optional.empty(), Optional.empty(), Optional.empty())))))),
                List.of(new MotifRetourVue(UUID.randomUUID(), "QUALITE", Map.of("fr-CA", "Qualité"), true)),
                Optional.of(new PriseHorsLigneVue(UUID.randomUUID(), SAISIE, List.of(new PriseHorsLigneVue.LigneHorsLigne(denree, "Farine",
                        UUID.randomUUID(), Optional.of(BigDecimal.ONE), Optional.of(SAISIE))))), PaquetSiteVue.Registres.AUCUN);

        // Act
        PaquetSiteReponse reponse = SynchronisationMappeur.paquet(paquet);

        // Assert
        assertThat(reponse.receptions().getFirst().numeroBonLivraison()).isEqualTo("BL-1");
        assertThat(reponse.receptions().getFirst().articles().getFirst().livree()).isNull();
        assertThat(reponse.receptions().getFirst().articles()).extracting(ArticlePaquetReponse::annonce).containsExactly(
                new AnnonceAvisPaquetReponse("ASN-1", "SUBSTITUTION", BigDecimal.ONE, "LOT-7", LocalDate.of(2027, 1, 15), "DN-9"),
                new AnnonceAvisPaquetReponse("ASN-1", "MANQUANT", BigDecimal.ZERO, null, null, null));
        assertThat(reponse.motifsRetour().getFirst().libelles()).containsEntry("fr-CA", "Qualité");
        assertThat(reponse.prise().lignes().getFirst().compteeLe()).isEqualTo(SAISIE);
        assertThat(SynchronisationMappeur.paquet(new PaquetSiteVue(paquet.site(), paquet.validite(), List.of(), List.of(),
                Optional.empty(), PaquetSiteVue.Registres.AUCUN)).prise()).isNull();
        assertThat(List.of(reponse.lieux(), Optional.ofNullable(reponse.production()), Optional.ofNullable(reponse.congelation()),
                Optional.ofNullable(reponse.denreesLot()))).containsExactly(List.of(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** Saisie d'un constat ou d'un compte (VF-15), sans contenu de registre. */
    record Saisie(UUID cle, String type, Instant saisieLe, ConstatSynchronisationDemande constat, CompteSynchronisationDemande compte) {

        OperationSynchronisationDemande demande() {
            return new OperationSynchronisationDemande(cle, type, saisieLe, constat, compte, null, null, null, null, null);
        }
    }

    private static List<String> codes(LotSynchronisationDemande demande) {
        try {
            SynchronisationMappeur.commande(LOCATAIRE, demande, CHEF);
            return List.of();
        } catch (ValidationEchouee echec) {
            return echec.erreurs().stream().map(erreur -> erreur.champ() + ":" + erreur.code()).toList();
        }
    }
}

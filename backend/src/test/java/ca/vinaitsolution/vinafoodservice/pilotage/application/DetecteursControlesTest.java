package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ContexteDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurModificationsApresCloture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPerteSuperieureStock;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPrixFacturesHorsConvenu;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPrixRecusHorsIntervalle;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurReceptionsExcedentaires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurServiSuperieurProduit;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FenetreDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourcesControles;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BilanMetsPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteStockPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrixFacturePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AnalyseFaussee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAnomalies;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrôles de cohérence entre modules (VF-39, EF-63, ADR 0167) : servi supérieur au produit, perte supérieure au stock, réception
 * supérieure à la commande, prix reçu hors de l'intervalle, modification après clôture — chacun lit son port en une fois pour tous
 * les sites, applique la tolérance du tenant et publie ses facteurs (ADR 0104).
 */
class DetecteursControlesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate HIER = BancAnomalies.AUJOURDHUI.minusDays(1);

    private final BancAnomalies banc = new BancAnomalies();
    private final UUID saute = UUID.randomUUID();
    private final UUID farine = UUID.randomUUID();

    private ContexteDetection contexte(ReglageAnomalie reglage) {
        return new ContexteDetection(banc.locataire, List.of(banc.siteCamp()), new FenetreDetection(BancAnomalies.AUJOURDHUI.minusDays(13),
                BancAnomalies.AUJOURDHUI, MAINTENANT, ZoneOffset.UTC), reglage, new ReferencesDetection(() -> Map.of(banc.diner, "Dîner")));
    }

    private ContexteDetection contexte(TypeAnomalie type) {
        return contexte(type.reglageParDefaut());
    }

    private static Map<String, String> facteurs(Anomalie anomalie) {
        return anomalie.facteurs().stream().collect(Collectors.toMap(Alerte.Facteur::code, Alerte.Facteur::valeur));
    }

    private BilanMetsPilotageVue bilan(String produites, String servies, String surplus, String perdues) {
        return new BilanMetsPilotageVue(HIER, banc.diner, new BilanMetsPilotageVue.Mets(saute, "Sauté de bœuf"), new BigDecimal(produites),
                new BilanMetsPilotageVue.Sorties(new BigDecimal(servies), new BigDecimal(surplus), new BigDecimal(perdues)));
    }

    private ArticleRecuPilotageVue article(String commandee, String livree, Optional<String> prixRecu, boolean substitue) {
        return new ArticleRecuPilotageVue(new ArticleRecuPilotageVue.Commande(UUID.randomUUID(), "CF-2026-0042", HIER), farine,
                "Farine tout usage", new ArticleRecuPilotageVue.Quantites(new BigDecimal(commandee), new BigDecimal(livree)),
                new ArticleRecuPilotageVue.Prix(new BigDecimal("20"), prixRecu.map(BigDecimal::new), substitue));
    }

    private ArticlesRecusPilotage articles(ArticleRecuPilotageVue... lus) {
        return (locataire, criteres) -> criteres.sites().contains(banc.camp) && criteres.du().equals(BancAnomalies.AUJOURDHUI.minusDays(13))
                ? Map.of(banc.camp, List.of(lus)) : Map.of();
    }

    private DenreesPilotage denrees(Map<UUID, DenreePilotageVue> connues) {
        return new DenreesPilotage() {
            @Override
            public Map<UUID, DenreePilotageVue> denrees(LocataireId locataire, Set<UUID> demandees) {
                return connues.entrySet().stream().filter(entree -> demandees.contains(entree.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            }

            @Override
            public List<DenreePilotageVue> rechercher(LocataireId locataire, String texte) {
                return List.of();
            }
        };
    }

    @Test
    void doitSignalerUnMetsDontLesSortiesDepassentLaProductionAvecSesFacteurs() {
        // Arrange
        DetecteurServiSuperieurProduit detecteur = new DetecteurServiSuperieurProduit((locataire, criteres) ->
                Map.of(banc.camp, List.of(bilan("40", "36", "5", "2"), bilan("40", "30", "5", "5"))));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.SERVI_SUPERIEUR_PRODUIT));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.type()).isEqualTo(TypeAnomalie.SERVI_SUPERIEUR_PRODUIT);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRODUCTION);
            assertThat(anomalie.objet().nom()).isEqualTo("Dîner");
            assertThat(anomalie.jour()).isEqualTo(HIER);
            assertThat(anomalie.cle()).endsWith(":" + saute);
            assertThat(facteurs(anomalie)).containsEntry("METS", "Sauté de bœuf").containsEntry("PRODUITES", "40")
                    .containsEntry("SERVIES", "36").containsEntry("SURPLUS", "5").containsEntry("PERDUES", "2")
                    .containsEntry("ECART_POURCENTAGE", "7.5").containsEntry("TOLERANCE_POURCENTAGE", "0");
        });
    }

    @Test
    void doitTolererUnDepassementDansLaToleranceDuTenant() {
        // Arrange
        DetecteurServiSuperieurProduit detecteur = new DetecteurServiSuperieurProduit((locataire, criteres) ->
                Map.of(banc.camp, List.of(bilan("40", "36", "5", "2"))));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(new ReglageAnomalie(TypeAnomalie.SERVI_SUPERIEUR_PRODUIT, true, 10, 0)));

        // Assert
        assertThat(anomalies).isEmpty();
    }

    @Test
    void doitSignalerUnePerteSuperieureAuStockNommeeParSaDenree() {
        // Arrange
        UUID mouvement = UUID.randomUUID();
        UUID inconnue = UUID.randomUUID();
        Instant hierMidi = Instant.parse("2026-12-04T12:00:00Z");
        DetecteurPerteSuperieureStock detecteur = new DetecteurPerteSuperieureStock((locataire, criteres) -> Map.of(banc.camp, List.of(
                new PerteStockPilotageVue(mouvement, farine, hierMidi, new BigDecimal("8"), new BigDecimal("5")),
                new PerteStockPilotageVue(UUID.randomUUID(), inconnue, hierMidi, new BigDecimal("3"), BigDecimal.ZERO),
                new PerteStockPilotageVue(UUID.randomUUID(), farine, hierMidi, new BigDecimal("5.1"), new BigDecimal("5")))),
                denrees(Map.of(farine, new DenreePilotageVue(farine, "Farine tout usage", UUID.randomUUID()))));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(new ReglageAnomalie(TypeAnomalie.PERTE_SUPERIEURE_STOCK, true, 5, 0)));

        // Assert
        assertThat(anomalies).hasSize(2);
        assertThat(anomalies.getFirst()).satisfies(anomalie -> {
            assertThat(anomalie.objet()).isEqualTo(new Anomalie.Objet(NatureObjetAnomalie.PERTE, banc.camp + "|" + HIER + "|" + farine,
                    "Farine tout usage"));
            assertThat(anomalie.cle()).endsWith(":" + mouvement);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(facteurs(anomalie)).containsEntry("PERDUE", "8").containsEntry("STOCK_AVANT", "5")
                    .containsEntry("ECART_POURCENTAGE", "60").containsEntry("TOLERANCE_POURCENTAGE", "5");
        });
        assertThat(anomalies.get(1).objet().nom()).isEqualTo(inconnue.toString());
    }

    @Test
    void doitNeLireAucuneDenreeSansPerteSuperieureAuStock() {
        // Arrange
        DetecteurPerteSuperieureStock detecteur = new DetecteurPerteSuperieureStock((locataire, criteres) -> Map.of(),
                denrees(Map.of()));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.PERTE_SUPERIEURE_STOCK));

        // Assert
        assertThat(anomalies).isEmpty();
        assertThat(detecteur.permissions()).containsExactly("inventaire.lire");
    }

    @Test
    void doitSignalerUneLivraisonSuperieureALaCommandeSaufSubstitution() {
        // Arrange
        DetecteurReceptionsExcedentaires detecteur = new DetecteurReceptionsExcedentaires(articles(
                article("10", "13", Optional.empty(), false), article("10", "13", Optional.of("21"), true),
                article("10", "10.4", Optional.empty(), false)));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.RECEPTION_SUPERIEURE_COMMANDE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.RECEPTION);
            assertThat(anomalie.objet().nom()).isEqualTo("Farine tout usage");
            assertThat(anomalie.jour()).isEqualTo(HIER);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(facteurs(anomalie)).containsEntry("COMMANDE", "CF-2026-0042").containsEntry("DENREE", "Farine tout usage")
                    .containsEntry("COMMANDEE", "10").containsEntry("LIVREE", "13").containsEntry("ECART_POURCENTAGE", "30")
                    .containsEntry("TOLERANCE_POURCENTAGE", "5");
        });
        assertThat(detecteur.permissions()).containsExactly("approvisionnement.lire");
    }

    @Test
    void doitSignalerUnPrixRecuHorsDeLIntervalleAutourDuPrixConvenu() {
        // Arrange
        DetecteurPrixRecusHorsIntervalle detecteur = new DetecteurPrixRecusHorsIntervalle(articles(
                article("10", "10", Optional.of("23"), true), article("10", "10", Optional.of("21"), true),
                article("10", "10", Optional.empty(), false)));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.PRIX_RECU_HORS_INTERVALLE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(facteurs(anomalie)).containsEntry("PRIX_CONVENU", "20").containsEntry("PRIX_RECU", "23")
                    .containsEntry("ECART_POURCENTAGE", "15").containsEntry("TOLERANCE_POURCENTAGE", "10");
        });
    }

    private PrixFacturePilotageVue ligneFacturee(String facture, String tolerance) {
        return new PrixFacturePilotageVue(new PrixFacturePilotageVue.Facture(UUID.randomUUID(), "F-2026-0042", HIER, "Distribution Nord",
                "CF-2026-0042", HIER.minusDays(2)), farine, "Farine tout usage", new BigDecimal("3"),
                new PrixFacturePilotageVue.Prix(new BigDecimal(facture), new BigDecimal("20"), new BigDecimal(tolerance), "CA-2026-014"));
    }

    private PrixFacturesPilotage factures(PrixFacturePilotageVue... lues) {
        return (locataire, criteres) -> criteres.sites().contains(banc.camp) && criteres.du().equals(BancAnomalies.AUJOURDHUI.minusDays(13))
                && criteres.au().equals(BancAnomalies.AUJOURDHUI) ? Map.of(banc.camp, List.of(lues)) : Map.of();
    }

    @Test
    void doitSignalerUnPrixFactureHorsDuPrixConvenuAvecLeContratEtLaLivraison() {
        // Arrange
        PrixFacturePilotageVue horsConvenu = ligneFacturee("22", "1");
        DetecteurPrixFacturesHorsConvenu detecteur = new DetecteurPrixFacturesHorsConvenu(factures(horsConvenu,
                ligneFacturee("20.40", "1"), ligneFacturee("22", "15")));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.type()).isEqualTo(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(anomalie.objet()).isEqualTo(new Anomalie.Objet(NatureObjetAnomalie.FACTURE, horsConvenu.cle(), "Farine tout usage"));
            assertThat(anomalie.cle()).isEqualTo("PRIX_FACTURE_HORS_CONVENU:FACTURE:" + horsConvenu.facture().id() + "|" + farine
                    + ":facture");
            assertThat(anomalie.siteId()).isEqualTo(banc.camp);
            assertThat(anomalie.jour()).isEqualTo(HIER);
            assertThat(anomalie.faussees()).containsExactly(AnalyseFaussee.RAPPORTS_COUTS);
            assertThat(anomalie.facteurs()).extracting(Alerte.Facteur::code).containsExactly("FACTURE", "FOURNISSEUR", "COMMANDE", "DENREE",
                    "ACCORD", "LIVREE_LE", "PRIX_CONVENU", "PRIX_FACTURE", "QUANTITE_FACTUREE", "ECART_POURCENTAGE", "ECART_MONTANT",
                    "TOLERANCE_POURCENTAGE", "TOLERANCE_MONTANT");
            assertThat(facteurs(anomalie)).containsEntry("FACTURE", "F-2026-0042").containsEntry("FOURNISSEUR", "Distribution Nord")
                    .containsEntry("COMMANDE", "CF-2026-0042").containsEntry("ACCORD", "CA-2026-014")
                    .containsEntry("LIVREE_LE", HIER.minusDays(2).toString()).containsEntry("PRIX_CONVENU", "20")
                    .containsEntry("PRIX_FACTURE", "22").containsEntry("QUANTITE_FACTUREE", "3").containsEntry("ECART_POURCENTAGE", "10")
                    .containsEntry("ECART_MONTANT", "6").containsEntry("TOLERANCE_POURCENTAGE", "2")
                    .containsEntry("TOLERANCE_MONTANT", "0");
        });
        assertThat(detecteur.code()).isEqualTo("prix-factures-hors-convenu");
    }

    @Test
    void doitTolererUnEcartSurLaLigneSousLaToleranceEnMontantDuTenant() {
        // Arrange
        DetecteurPrixFacturesHorsConvenu detecteur = new DetecteurPrixFacturesHorsConvenu(factures(ligneFacturee("22", "1")));

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(new ReglageAnomalie(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU, true, 2, 6)));

        // Assert
        assertThat(anomalies).isEmpty();
        assertThat(detecteur.detecter(contexte(new ReglageAnomalie(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU, true, 2, 5)))).hasSize(1);
    }

    @Test
    void doitSignalerUneSaisieFaiteApresLaClotureDeSaPeriodeAvecLesRolesDeSonAuteur() {
        // Arrange
        banc.roles.put(BancAnomalies.CHEF, List.of("Chef de cuisine"));
        LocalDate octobre = LocalDate.of(2026, 10, 30);
        banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRESENCE, octobre, banc.diner, Optional.of(140), BancAnomalies.CHEF,
                MAINTENANT.minusSeconds(3_600)));
        banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRESENCE, HIER, banc.diner, Optional.of(150), BancAnomalies.CHEF,
                MAINTENANT.minusSeconds(1_800)));
        banc.saisir(banc.camp, new BancAnomalies.Saisie("approvisionnement.inconnue", octobre, banc.diner, Optional.of(1),
                BancAnomalies.CHEF, MAINTENANT.minusSeconds(900)));
        DetecteurModificationsApresCloture detecteur = new DetecteurModificationsApresCloture(banc.lecteurSaisies(), banc.auteurs());

        // Act
        List<Anomalie> anomalies = detecteur.detecter(contexte(TypeAnomalie.MODIFICATION_APRES_CLOTURE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.jour()).isEqualTo(octobre);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRESENCE);
            assertThat(facteurs(anomalie)).containsEntry("JOUR_CONCERNE", "2026-10-30").containsEntry("CLOTURE_LE", "2026-11-05")
                    .containsEntry("DELAI_CLOTURE_JOURS", "5").containsEntry("VALEUR", "140")
                    .containsEntry("ROLES_AUTEURS", "Chef de cuisine");
        });
        assertThat(detecteur.permissions()).isEmpty();
    }

    @Test
    void doitTaireUneSaisieApresClotureSansValeurNiRoleConnu() {
        // Arrange
        banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRODUCTION, LocalDate.of(2026, 10, 1), banc.diner, Optional.empty(),
                BancAnomalies.COMMIS, MAINTENANT.minusSeconds(60)));

        // Act
        List<Anomalie> anomalies = new DetecteurModificationsApresCloture(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.MODIFICATION_APRES_CLOTURE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> assertThat(facteurs(anomalie)).doesNotContainKeys("VALEUR",
                "ROLES_AUTEURS"));
    }

    @Test
    void doitInscrireLesControlesAuRegistreDansLOrdreDuCatalogue() {
        // Arrange
        SourcesControles sources = new SourcesControles((locataire, criteres) -> Map.of(), (locataire, criteres) -> Map.of(),
                denrees(Map.of()), new SourcesControles.Achats(articles(), factures()));

        // Act
        List<DetecteurAnomalies> detecteurs = sources.detecteurs();

        // Assert
        assertThat(detecteurs).extracting(DetecteurAnomalies::type).containsExactly(TypeAnomalie.SERVI_SUPERIEUR_PRODUIT,
                TypeAnomalie.PERTE_SUPERIEURE_STOCK, TypeAnomalie.RECEPTION_SUPERIEURE_COMMANDE, TypeAnomalie.PRIX_RECU_HORS_INTERVALLE,
                TypeAnomalie.PRIX_FACTURE_HORS_CONVENU);
        assertThat(detecteurs).extracting(DetecteurAnomalies::code).containsExactly("servi-superieur-produit", "perte-superieure-stock",
                "reception-superieure-commande", "prix-recus-hors-intervalle", "prix-factures-hors-convenu");
        assertThat(detecteurs.getFirst().permissions()).containsExactly(DetecteurAnomalies.LECTURE_PRODUCTION);
        assertThat(detecteurs.getLast().permissions()).containsExactly("finance.controle.lire");
    }
}

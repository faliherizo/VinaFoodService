package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CollectionsAbsentes;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesMemoire;
import ca.vinaitsolution.vinafoodservice.integration.doublure.PasserelleComptableContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ProfilODataRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ProfilsODataMemoire;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurSapBtpAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Stratégie SAP BTP OData v4 (VF-27, ADR 0161) face au serveur comptable simulé : contrat du port, jeton OAuth 2.0 obtenu par les
 * identifiants du client tirés du coffre, pagination par {@code @odata.nextLink} bornée et cantonnée à l'hôte, filtre des
 * modifications, clé d'idempotence des écritures, réponses refusées ou illisibles. Aucun appel hors de la machine.
 */
class ConnecteurSapBtpAdaptateurTest implements PasserelleComptableContrat {

    private static final String JETON = "{\"access_token\":\"jeton-acces\",\"token_type\":\"bearer\",\"expires_in\":3600}";
    private static final String BUDGETS = """
            {"value":[{"Document":"BUD-1","CostCenter":"CC100","FiscalYear":2026,"Currency":"CAD",
              "MonthlyAmounts":["100.00",200.5,"x",null]}],"@odata.nextLink":"Budgets2?$skiptoken=2"}""";
    private static final String BUDGETS_SUITE = """
            {"value":[{"Document":"BUD-2","CostCenter":"CC200","FiscalYear":"2026","MonthlyAmounts":[]}]}""";
    private static final String FACTURES = """
            {"value":[{"Document":"FAC-1","Supplier":"F100","InvoiceNumber":"F-42","DocumentDate":"2026-11-30","PurchaseOrder":"C-1",
              "Currency":"CAD","Items":[{"Material":"MAT-1","Quantity":"2","NetPrice":12.5}]},
              {"Document":"FAC-2","Supplier":7,"DocumentDate":"30/11/2026"}]}""";
    private static final String PAIEMENTS = """
            {"value":[{"Document":"PAI-1","Supplier":"F100","InvoiceNumber":"F-42","PaymentDate":"2026-12-01","Amount":"25.00"}]}""";

    /** Document de métadonnées (CSDL XML) déclarant les collections du profil par défaut. */
    private static final String METADONNEES = """
            <edmx:Edmx Version="4.0"><edmx:DataServices><Schema Namespace="essai"><EntityContainer Name="Conteneur">
            <EntitySet Name="Budgets"/><EntitySet Name="SupplierInvoices"/><EntitySet Name="SupplierPayments"/>
            <EntitySet Name="Commitments"/><EntitySet Name="CreditChargeRequests"/></EntityContainer>
            <EntityType Name="Facture"><NavigationProperty Name="Items"/></EntityType></Schema></edmx:DataServices></edmx:Edmx>""";

    private final FournisseurSimule simule = new FournisseurSimule();
    private final LocataireId locataire = EchangesFabrique.locataire();
    private final EchangesMemoire hotes = new EchangesMemoire();
    private final ProfilsODataMemoire profils = new ProfilsODataMemoire();
    private final ConnecteurSapBtpAdaptateur sap = new ConnecteurSapBtpAdaptateur(new ClientODataComptable(FournisseurSimule.client(
            new ClientHttpEchanges.Reglages(Duration.ofSeconds(2), Duration.ofSeconds(2), 1_000_000, true)),
            SecretsEssai.locaux(Map.of(locataire.valeur() + "/comptable-essai", "client-essai:secret essai&=",
                    locataire.valeur() + "/sans-separateur", "secret-seul")), hotes, JsonMapper.builder().build()), profils);

    ConnecteurSapBtpAdaptateurTest() {
        hotes.enregistrer(ListeHotesAutorises.vide(locataire).remplacer(new HotesAutorises(Set.of("localhost")),
                EchangesFabrique.modification(0)), VersionAgregat.INITIALE);
        simule.programmer("/oauth/token", FournisseurSimule.Reponse.ok(JETON));
        simule.programmer("/Budgets", FournisseurSimule.Reponse.ok(BUDGETS));
        simule.programmer("/Budgets2", FournisseurSimule.Reponse.ok(BUDGETS_SUITE));
        simule.programmer("/SupplierInvoices", FournisseurSimule.Reponse.ok(FACTURES));
        simule.programmer("/SupplierPayments", FournisseurSimule.Reponse.ok(PAIEMENTS));
        simule.programmer("/Commitments", new FournisseurSimule.Reponse(201, "", Duration.ZERO));
        simule.programmer("/CreditChargeRequests", new FournisseurSimule.Reponse(201, "", Duration.ZERO));
        simule.programmer("/$metadata", FournisseurSimule.Reponse.ok(METADONNEES));
    }

    @AfterEach
    void arreter() {
        simule.close();
    }

    @Override
    public PasserelleComptable passerelle() {
        return sap;
    }

    @Override
    public ConnecteurComptable connecteurComptable() {
        return connecteur(locataire, "comptable-essai");
    }

    private ConnecteurComptable connecteur(LocataireId tenant, String secret) {
        ConnecteurComptable.Acces acces = new ConnecteurComptable.Acces(Optional.of(new AdresseConnecteur(simule.adresse())),
                Optional.of(new AdresseConnecteur(simule.adresse() + "/oauth/token")), Optional.of(new ReferenceSecret(secret)));
        return new ConnecteurComptable(tenant, new ConnecteurComptable.Parametres(new CodeProtocole(ConnecteurSapBtpAdaptateur.CODE), acces,
                ComptabiliteFabrique.TOUTES, ComptabiliteFabrique.cadences(24, 168), true),
                ComptabiliteFabrique.connecteur(tenant, ConnecteurSapBtpAdaptateur.CODE).revision());
    }

    @Test
    void doitSuivreLesPagesEtLireLesMontantsTexteOuNombre() {
        // Act
        List<BudgetExterneVue> budgets = sap.budgets(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(budgets).containsExactly(new BudgetExterneVue("BUD-1", "CC100", 2026, Arrays.asList(new BigDecimal("100.00"),
                new BigDecimal("200.5"), null, null), "CAD"), new BudgetExterneVue("BUD-2", "CC200", 0, List.of(), null));
    }

    @Test
    void doitObtenirLeJetonParLesIdentifiantsDuClientPuisLePresenterEnPorteur() {
        // Act
        sap.tester(connecteurComptable());

        // Assert
        String identifiants = Base64.getEncoder().encodeToString("client-essai:secret essai&=".getBytes(StandardCharsets.UTF_8));
        assertThat(simule.recues()).extracting(FournisseurSimule.Recue::methode, FournisseurSimule.Recue::chemin,
                recue -> recue.entetes().get("Authorization"), FournisseurSimule.Recue::corps).containsExactly(
                tuple("POST", "/v1/oauth/token", "Basic " + identifiants, "grant_type=client_credentials"),
                tuple("GET", "/v1/$metadata", "Bearer jeton-acces", ""));
    }

    @Test
    void doitNeDemanderQueLesModificationsDepuisLeDernierSucces() {
        // Act
        sap.factures(connecteurComptable(), Optional.of(EchangesFabrique.LE));

        // Assert
        assertThat(simule.recues().getLast().requete()).isEqualTo("$expand=Items&$filter=LastChangeDateTime%20ge%202026-12-01T14%3A00%3A00Z");
    }

    @Test
    void doitLireLesFacturesEtTaireLesValeursIllisibles() {
        // Act
        List<FactureExterneVue> factures = sap.factures(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(factures).containsExactly(new FactureExterneVue("FAC-1", "F100", new FactureExterneVue.PieceFactureExterne("F-42",
                LocalDate.parse("2026-11-30"), "C-1", "CAD"), List.of(new FactureExterneVue.ArticleFactureExterne("MAT-1",
                new BigDecimal("2"), new BigDecimal("12.5")))), new FactureExterneVue("FAC-2", null,
                new FactureExterneVue.PieceFactureExterne(null, null, null, null), List.of()));
    }

    @Test
    void doitLireLesPaiements() {
        // Act
        List<PaiementExterneVue> paiements = sap.paiements(connecteurComptable(), Optional.empty());

        // Assert
        assertThat(paiements).containsExactly(new PaiementExterneVue("PAI-1", "F100", "F-42", LocalDate.parse("2026-12-01"),
                new BigDecimal("25.00")));
    }

    @Test
    void doitPoserLEngagementAvecSaCleDIdempotence() {
        // Act
        sap.envoyer(connecteurComptable(), PasserelleComptableContrat.ecriture("ENGAGEMENT"));

        // Assert
        assertThat(simule.recues().getLast()).satisfies(recue -> assertThat(List.of(recue.methode(), recue.chemin(),
                recue.entetes().get("Idempotency-key"), recue.corps())).containsExactly("POST", "/v1/Commitments",
                "ENGAGEMENT:3f1c2a5e-0000-4000-8000-000000000001", """
                {"Reference":"C-2026-0042","Nature":"ENGAGEMENT","CostCenter":"CC100","Supplier":"F100","PostingDate":"2026-12-01",\
                "Amount":"1250.40","Currency":"CAD"}"""));
    }

    @Test
    void doitPoserLesDemandesDeCreditOuDeChargeDansLeurEnsemble() {
        // Act
        sap.envoyer(connecteurComptable(), PasserelleComptableContrat.ecriture("DEMANDE_CREDIT"));

        // Assert
        assertThat(simule.recues().getLast().chemin()).isEqualTo("/v1/CreditChargeRequests");
    }

    @Test
    void doitTenirUneEcritureDejaRecueCommeAccusee() {
        // Arrange
        simule.programmer("/Commitments", new FournisseurSimule.Reponse(409, "{}", Duration.ZERO));

        // Act
        sap.envoyer(connecteurComptable(), PasserelleComptableContrat.ecriture("ENGAGEMENT"));

        // Assert
        assertThat(simule.recues()).hasSize(2);
    }

    @ParameterizedTest
    @CsvSource({
            "/Commitments, 422, integration.comptable.refus-systeme",
            "/Commitments, 401, integration.comptable.authentification-refusee",
            "/Commitments, 403, integration.comptable.authentification-refusee",
            "/oauth/token, 400, integration.comptable.authentification-refusee"
    })
    void doitTraduireUnRefusDuSystemeComptable(String chemin, int statut, String code) {
        // Arrange
        simule.programmer(chemin, new FournisseurSimule.Reponse(statut, "{}", Duration.ZERO));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.envoyer(connecteur, PasserelleComptableContrat.ecriture(
                "ENGAGEMENT"))).satisfies(echec -> assertThat(echec.code()).isEqualTo(code));
    }

    @ParameterizedTest
    @CsvSource({"401", "403"})
    void doitRelireLeSecretUneFoisQuandLeServeurDAutorisationLeRefuse(int statut) {
        // Arrange
        simule.programmer("/oauth/token", new FournisseurSimule.Reponse(statut, "{}", Duration.ZERO));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act
        Throwable echec = catchThrowable(() -> sap.tester(connecteur));

        // Assert
        assertThat(echec).isInstanceOfSatisfying(EchangeEchoue.class,
                refus -> assertThat(refus.code()).isEqualTo(EchangeEchoue.AUTHENTIFICATION_REFUSEE));
        assertThat(simule.recues()).extracting(FournisseurSimule.Recue::chemin).containsExactly("/v1/oauth/token", "/v1/oauth/token");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "/oauth/token | {\"token_type\":\"bearer\"}",
            "/oauth/token | {\"access_token\":\"  \"}",
            "/Budgets | pas du json",
            "/Budgets | [1,2]",
            "/Budgets | {\"value\":{}}",
            "/Budgets | {\"value\":[],\"@odata.nextLink\":42}",
            "/Budgets | {\"value\":[],\"@odata.nextLink\":\"http://[malforme\"}",
            "/Budgets | {\"value\":[],\"@odata.nextLink\":\"Budgets\"}"
    })
    void doitRefuserUneReponseIllisibleOuSansFin(String chemin, String corps) {
        // Arrange
        simule.programmer(chemin, FournisseurSimule.Reponse.ok(corps));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(connecteur, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.REPONSE_ILLISIBLE));
    }

    @Test
    void doitRefuserPlusDeLignesQueLeMaximum() {
        // Arrange
        simule.programmer("/Budgets", FournisseurSimule.Reponse.ok("{\"value\":[" + "{},".repeat(PasserelleComptable.LIGNES_MAXIMUM)
                + "{}]}"));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(connecteur, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.REPONSE_ILLISIBLE));
    }

    @Test
    void doitRefuserUnePageSuivanteSurUnAutreHote() {
        // Arrange
        simule.programmer("/Budgets", FournisseurSimule.Reponse.ok("{\"value\":[],\"@odata.nextLink\":\"https://ailleurs.example/v1/x\"}"));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(connecteur, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE));
    }

    @Test
    void doitRefuserUnePageSuivanteSurUnAutreSchema() {
        // Arrange
        simule.programmer("/Budgets", FournisseurSimule.Reponse.ok("{\"value\":[],\"@odata.nextLink\":\"http://localhost/v1/x\"}"));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(connecteur, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE));
    }

    @Test
    void doitRefuserUnHoteRetireDeLaListeAutorisee() {
        // Arrange
        ConnecteurComptable ailleurs = connecteur(EchangesFabrique.locataire(), "comptable-essai");

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.tester(ailleurs))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE));
    }

    @Test
    void doitRefuserUnConnecteurSansAdresse() {
        // Arrange
        ConnecteurComptable sansAdresse = new ConnecteurComptable(locataire, new ConnecteurComptable.Parametres(
                new CodeProtocole(ConnecteurSapBtpAdaptateur.CODE), new ConnecteurComptable.Acces(Optional.empty(), Optional.empty(),
                Optional.of(new ReferenceSecret("comptable-essai"))), ComptabiliteFabrique.TOUTES, ComptabiliteFabrique.cadences(24, 168),
                true), connecteurComptable().revision());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(sansAdresse, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE));
    }

    @ParameterizedTest
    @CsvSource({"absent-du-coffre", "sans-separateur"})
    void doitExigerDesIdentifiantsDuClientDansLeCoffre(String secret) {
        // Arrange
        ConnecteurComptable connecteur = connecteur(locataire, secret);

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.tester(connecteur))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.SECRET_ABSENT));
    }

    @Test
    void doitRefuserUnConnecteurSansSecret() {
        // Arrange
        ConnecteurComptable connecteur = connecteurComptable();
        ConnecteurComptable sansSecret = new ConnecteurComptable(locataire, new ConnecteurComptable.Parametres(
                connecteur.parametres().protocole(), new ConnecteurComptable.Acces(Optional.empty(), connecteur.parametres().acces().jeton(),
                Optional.empty()), ComptabiliteFabrique.TOUTES, ComptabiliteFabrique.cadences(24, 168), true), connecteur.revision());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> sap.budgets(sansSecret, Optional.empty()))
                .satisfies(echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.SECRET_ABSENT));
    }

    @Test
    void doitComposerLaLectureDesNomsDuProfilRenommeEtEnvoyerLeSecretDansLeCorps() {
        // Arrange
        profils.enregistrer(ProfilOData.parDefaut(locataire).remplacer(ProfilODataRepositoryContrat.renomme(),
                EchangesFabrique.modification(0)), VersionAgregat.INITIALE);
        simule.programmer("/ZBudgetsCds", FournisseurSimule.Reponse.ok("""
                {"value":[{"Document":"BUD-9","KOSTL":"CC900","FiscalYear":2027,"Currency":"CAD","MonthlyAmounts":[]}]}"""));

        // Act
        List<BudgetExterneVue> budgets = sap.budgets(connecteurComptable(), Optional.of(EchangesFabrique.LE));

        // Assert
        assertThat(budgets).containsExactly(new BudgetExterneVue("BUD-9", "CC900", 2027, List.of(), "CAD"));
        assertThat(simule.recues()).extracting(FournisseurSimule.Recue::chemin, FournisseurSimule.Recue::requete,
                recue -> recue.entetes().get("Authorization"), FournisseurSimule.Recue::corps).containsExactly(
                tuple("/v1/oauth/token", "", null,
                        "grant_type=client_credentials&client_id=client-essai&client_secret=secret%20essai%26%3D"),
                tuple("/v1/ZBudgetsCds", "$filter=ChangedOn%20ge%202026-12-01T14%3A00%3A00Z", "Bearer jeton-acces", ""));
    }

    @Test
    void doitEcrireSousLesNomsDuProfil() {
        // Arrange
        Map<ChampOData, NomOData> champs = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.champs());
        champs.put(ChampOData.REFERENCE, new NomOData("XBLNR"));
        Map<CollectionOData, NomOData> collections = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.collections());
        collections.put(CollectionOData.DEMANDES, new NomOData("ZDemandes"));
        profils.enregistrer(ProfilOData.parDefaut(locataire).remplacer(new ProfilOData.Contenu(collections, champs,
                new NomOData("LastChangeDateTime"), EnvoiSecret.BASIC), EchangesFabrique.modification(0)), VersionAgregat.INITIALE);
        simule.programmer("/ZDemandes", new FournisseurSimule.Reponse(201, "", Duration.ZERO));

        // Act
        sap.envoyer(connecteurComptable(), PasserelleComptableContrat.ecriture("DEMANDE_CREDIT"));

        // Assert
        assertThat(simule.recues().getLast()).satisfies(recue -> {
            assertThat(recue.chemin()).isEqualTo("/v1/ZDemandes");
            assertThat(recue.corps()).startsWith("{\"XBLNR\":\"C-2026-0042\",\"Nature\":\"DEMANDE_CREDIT\"");
        });
    }

    @Test
    void doitNommerLesCollectionsDuProfilAbsentesDesMetadonnees() {
        // Arrange
        simule.programmer("/$metadata", FournisseurSimule.Reponse.ok("""
                <EntityContainer Name="Conteneur"><EntitySet Name="Budgets"/><EntitySet Name="SupplierInvoices"/>
                <EntitySet Name="SupplierPaymentsV2"/><NavigationProperty Name="Items"/></EntityContainer>"""));
        ConnecteurComptable connecteur = connecteurComptable();

        // Act & Assert
        assertThatExceptionOfType(CollectionsAbsentes.class).isThrownBy(() -> sap.tester(connecteur))
                .satisfies(echec -> assertThat(echec.absentes()).containsExactly("Commitments", "CreditChargeRequests",
                        "SupplierPayments"));
    }

    @Test
    void doitReconnaitreLesCollectionsDesMetadonneesEnJson() {
        // Arrange
        simule.programmer("/$metadata", FournisseurSimule.Reponse.ok("""
                {"$Version":"4.01","essai":{"Conteneur":{"Budgets":{},"SupplierInvoices" : {},"SupplierPayments":{},"Commitments":{},
                "CreditChargeRequests":{}},"Facture":{"Items":{"$Kind":"NavigationProperty"}}}}"""));

        // Act
        sap.tester(connecteurComptable());

        // Assert
        assertThat(simule.recues().getLast().chemin()).isEqualTo("/v1/$metadata");
    }

    @Test
    void doitExigerLeReseau() {
        // Act
        boolean exige = sap.exigeAdresse();

        // Assert
        assertThat(exige).isTrue();
    }
}

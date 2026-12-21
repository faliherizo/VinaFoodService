package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PrixTireVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ConnecteurFournisseurContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesMemoire;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur.ConnecteurRestJsonAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Stratégie API REST JSON générique (VF-28, ADR 0157) face au serveur fournisseur simulé : contrat du port, jeton porteur tiré du
 * coffre (relu une fois après un refus 401, VF-61), clé d'idempotence du bon, hôte revérifié à l'appel, réponses refusées, illisibles ou trop longues, délai dépassé.
 */
class ConnecteurRestJsonAdaptateurTest implements ConnecteurFournisseurContrat {

    /**
     * Délai de réponse du client : assez large pour qu'une réponse immédiate du fournisseur simulé arrive même sur une machine
     * chargée (800 ms échouait), plus court que la réponse retardée de 2 s qui éprouve le dépassement.
     */
    private static final Duration DELAI_REPONSE = Duration.ofMillis(1500);

    private static final String LISTE = """
            {"enVigueurLe":"2026-12-08","prix":[{"codeProduit":"DN-44120","prix":"52.40"},{"codeProduit":"DN-20410","prix":23.15}]}""";

    private final FournisseurSimule simule = new FournisseurSimule();
    private final LocataireId locataire = EchangesFabrique.locataire();
    private final EchangesMemoire hotes = new EchangesMemoire();
    private final ConnecteurRestJsonAdaptateur rest = new ConnecteurRestJsonAdaptateur(FournisseurSimule.client(
            new ClientHttpEchanges.Reglages(Duration.ofSeconds(2), DELAI_REPONSE, 4096, true)),
            SecretsEssai.locaux(Map.of(locataire.valeur() + "/fournisseur-essai", "jeton-essai")), hotes, JsonMapper.builder().build());

    ConnecteurRestJsonAdaptateurTest() {
        hotes.enregistrer(ListeHotesAutorises.vide(locataire).remplacer(new HotesAutorises(Set.of("localhost")),
                EchangesFabrique.modification(0)), VersionAgregat.INITIALE);
        simule.programmer("/prix", FournisseurSimule.Reponse.ok(LISTE));
        simule.programmer("/bons", new FournisseurSimule.Reponse(201, "", Duration.ZERO));
        simule.programmer("/sante", FournisseurSimule.Reponse.ok("{\"etat\":\"ok\"}"));
    }

    @AfterEach
    void arreter() {
        simule.close();
    }

    @Override
    public ConnecteurFournisseur strategie() {
        return rest;
    }

    @Override
    public Connecteur connecteur() {
        return connecteur(Optional.of("fournisseur-essai"));
    }

    private Connecteur connecteur(Optional<String> secret) {
        return new Connecteur(locataire, EchangesFabrique.fournisseur(), new Connecteur.Parametres(new CodeProtocole("rest-json"),
                Optional.of(new AdresseConnecteur(simule.adresse())), secret.map(ReferenceSecret::new), Set.of(Capacite.PRIX, Capacite.BONS),
                FrequenceTirage.A_LA_DEMANDE, true), EchangesFabrique.connecteur("rest-json", Capacite.PRIX).revision());
    }

    @Test
    void doitLireLesPrixTexteOuNombreEtLaDate() {
        // Act
        ListePrixTireeVue liste = rest.tirerPrix(connecteur());

        // Assert
        assertThat(List.of(liste.enVigueurLe(), liste.prix())).containsExactly(LocalDate.of(2026, 12, 8),
                List.of(new PrixTireVue("DN-44120", "52.40"), new PrixTireVue("DN-20410", "23.15")));
    }

    @Test
    void doitPresenterLeJetonDuCoffreEnPorteur() {
        // Act
        rest.tester(connecteur());

        // Assert
        assertThat(simule.recues()).singleElement().satisfies(recue -> assertThat(List.of(recue.methode(), recue.chemin(),
                recue.entetes().get("Authorization"))).containsExactly("GET", "/v1/sante", "Bearer jeton-essai"));
    }

    @Test
    void doitPoserLeNumeroDeCommandeEnCleDIdempotence() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());

        // Act
        rest.envoyerBon(connecteur(), envoi);

        // Assert
        assertThat(simule.recues()).singleElement().satisfies(recue -> assertThat(List.of(recue.methode(),
                recue.entetes().get("Idempotency-key"), recue.corps())).containsExactly("POST", EchangesFabrique.NUMERO_COMMANDE,
                envoi.destination().contenu()));
    }

    @Test
    void doitTenirUnBonDejaRecuCommeAccuse() {
        // Arrange
        simule.programmer("/bons", new FournisseurSimule.Reponse(409, "{}", Duration.ZERO));
        EnvoiBon envoi = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());

        // Act
        rest.envoyerBon(connecteur(), envoi);

        // Assert
        assertThat(simule.recues()).hasSize(1);
    }

    @Test
    void doitRefuserUnBonRejeteParLeFournisseur() {
        // Arrange
        simule.programmer("/bons", new FournisseurSimule.Reponse(422, "{}", Duration.ZERO));
        EnvoiBon envoi = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.envoyerBon(connecteur, envoi))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.REFUS_FOURNISSEUR);
    }

    @Test
    void doitRefuserUnEssaiRejeteParLeFournisseur() {
        // Arrange
        simule.programmer("/sante", new FournisseurSimule.Reponse(401, "{}", Duration.ZERO));
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.REFUS_FOURNISSEUR);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pas du json", "{\"prix\":[]}", "{\"enVigueurLe\":\"2026-12-08\"}", "{\"enVigueurLe\":\"demain\",\"prix\":[]}",
            "{\"enVigueurLe\":\"2026-12-08\",\"prix\":[null]}", "{\"enVigueurLe\":\"2026-12-08\",\"prix\":[{\"prix\":\"1\"}]}",
            "{\"enVigueurLe\":\"2026-12-08\",\"prix\":[{\"codeProduit\":\"A\"}]}"})
    void doitRefuserUneListeIllisible(String corps) {
        // Arrange
        simule.programmer("/prix", FournisseurSimule.Reponse.ok(corps));
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tirerPrix(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.REPONSE_ILLISIBLE);
    }

    @Test
    void doitRefuserUneListeTropLongue() {
        // Arrange
        simule.programmer("/prix", FournisseurSimule.Reponse.ok("{\"enVigueurLe\":\"2026-12-08\",\"prix\":[" + "{},".repeat(2000) + "{}]}"));
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tirerPrix(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.REPONSE_ILLISIBLE);
    }

    @Test
    void doitAbandonnerApresLeDelaiDeReponse() {
        // Arrange
        simule.programmer("/sante", new FournisseurSimule.Reponse(200, "{}", Duration.ofSeconds(2)));
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.DELAI);
    }

    @Test
    void doitRefuserSansSecretAuCoffre() {
        // Arrange
        Connecteur connecteur = connecteur(Optional.of("absent"));

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.SECRET_ABSENT);
    }

    @Test
    void doitRefuserSansReferenceDeSecret() {
        // Arrange
        Connecteur connecteur = connecteur(Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.SECRET_ABSENT);
    }

    @Test
    void doitRefuserUnHoteRetireDesHotesAutorisesDepuisLeReglage() {
        // Arrange
        hotes.enregistrer(hotes.charger(locataire).remplacer(HotesAutorises.AUCUN, EchangesFabrique.modification(1)),
                new VersionAgregat(1));
        Connecteur connecteur = connecteur();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(connecteur))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE);
    }

    @Test
    void doitRefuserUnConnecteurSansAdresse() {
        // Arrange
        Connecteur sansAdresse = new Connecteur(locataire, EchangesFabrique.fournisseur(), new Connecteur.Parametres(
                new CodeProtocole("rest-json"), Optional.empty(), Optional.empty(), Set.of(Capacite.PRIX), FrequenceTirage.A_LA_DEMANDE,
                true), connecteur().revision());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> rest.tester(sansAdresse))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE);
    }

    @Test
    void doitExigerUneAdresse() {
        // Act
        boolean exige = rest.exigeAdresse();

        // Assert
        assertThat(exige).isTrue();
    }

    @Test
    void doitRelireLeSecretTourneAuCoffreEtRejouerLAppelApresUnRefus() {
        // Arrange
        AtomicReference<String> auCoffre = new AtomicReference<>("jeton-ancien");
        AtomicInteger lectures = new AtomicInteger();
        ConnecteurRestJsonAdaptateur tournant = adaptateur((locataireLu, reference) -> {
            lectures.incrementAndGet();
            return VersionsSecret.seule(new ValeurSecrete(auCoffre.get()));
        });
        Connecteur connecteur = connecteur();
        tournant.tester(connecteur);
        auCoffre.set("jeton-nouveau");
        simule.exiger("/sante", "Bearer jeton-nouveau");

        // Act
        tournant.tester(connecteur);

        // Assert
        assertThat(simule.recues()).extracting(recue -> recue.entetes().get("Authorization"))
                .containsExactly("Bearer jeton-ancien", "Bearer jeton-ancien", "Bearer jeton-nouveau");
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitEchouerApresUneSeuleRelectureQuandLeFournisseurRefuseEncore() {
        // Arrange
        AtomicInteger lectures = new AtomicInteger();
        ConnecteurRestJsonAdaptateur refuse = adaptateur((locataireLu, reference) -> {
            lectures.incrementAndGet();
            return VersionsSecret.seule(new ValeurSecrete("jeton-perime"));
        });
        simule.exiger("/bons", "Bearer jeton-attendu");
        Connecteur connecteur = connecteur();
        EnvoiBon envoi = EchangesFabrique.envoi(locataire, connecteur.fournisseur(), UUID.randomUUID());

        // Act
        Throwable echec = catchThrowable(() -> refuse.envoyerBon(connecteur, envoi));

        // Assert
        assertThat(echec).isInstanceOfSatisfying(EchangeEchoue.class,
                refus -> assertThat(refus.code()).isEqualTo(EchangeEchoue.REFUS_FOURNISSEUR));
        assertThat(simule.recues()).hasSize(2);
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitRejouerUnRefus403CommeUnRefus401() {
        // Arrange
        simule.programmer("/sante", new FournisseurSimule.Reponse(403, "{}", Duration.ZERO));
        Connecteur connecteur = connecteur();

        // Act
        Throwable echec = catchThrowable(() -> rest.tester(connecteur));

        // Assert
        assertThat(echec).isInstanceOfSatisfying(EchangeEchoue.class,
                refus -> assertThat(refus.code()).isEqualTo(EchangeEchoue.REFUS_FOURNISSEUR));
        assertThat(simule.recues()).hasSize(2);
    }

    private ConnecteurRestJsonAdaptateur adaptateur(CoffreSecrets coffre) {
        return new ConnecteurRestJsonAdaptateur(FournisseurSimule.client(new ClientHttpEchanges.Reglages(Duration.ofSeconds(2),
                DELAI_REPONSE, 4096, true)), new SecretsConnecteurs(coffre, new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z")),
                SecretsEssai.REGLAGES), hotes, JsonMapper.builder().build());
    }
}

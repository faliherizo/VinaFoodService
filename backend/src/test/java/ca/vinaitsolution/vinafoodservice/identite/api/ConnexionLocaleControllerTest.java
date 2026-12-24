package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-02 sur la chaîne réelle (PostgreSQL, RLS, sécurité, décodeur commun) : connexion locale, anti-énumération, verrouillage,
 * politique nommée, lien à usage unique et expirant, révocation des sessions, isolation des tenants, administration du mode.
 */
class ConnexionLocaleControllerTest extends IntegrationPostgres {

    private static final String RACINE = "/api/v1/connexion/locale";
    private static final String BON = "Hopital-2026";
    private static final String REFUS = "identite.connexion.refusee";

    private final UUID tenant = UUID.randomUUID();
    private final String organisation = "t-" + tenant.toString().replace("-", "");
    private final String administrateur = Jetons.porteur(tenant, "identite.lire", "identite.administrer");
    private String sujet;
    private UUID utilisateur;

    @Autowired
    private LimiteDebit limite;

    @BeforeEach
    void preparer() throws Exception {
        sujet = "local-" + UUID.randomUUID().toString().substring(0, 8);
        utilisateur = inscrireLecteur(sujet);
        reglerConnexionLocale(true, 3);
        // VM-06 : MockMvc présente 127.0.0.1 ; déclarée interne, la connexion locale n'exige pas de second facteur.
        proprietaire().sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (:t, :i, '127.0.0.0/8', "
                + "'Machine locale') ON CONFLICT DO NOTHING").param("t", tenant).param("i", UUID.randomUUID()).update();
        envoyer(administrateur, "/api/v1/acces/utilisateurs/" + utilisateur + "/compte-local", "{\"courriel\": \"" + sujet + "@exemple.qc.ca\"}")
                .andExpect(status().isAccepted());
    }

    /** Utilisateur actif muni d'un rôle « identite.lire » (connexion locale : aucune permission dans le jeton). */
    private UUID inscrireLecteur(String identifiant) {
        UUID id = UUID.randomUUID();
        UUID role = UUID.randomUUID();
        var base = proprietaire();
        base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :id, :s, 'Local', true)")
                .param("t", tenant).param("id", id).param("s", identifiant).update();
        base.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t, :r, :c, 'Lecteur local')")
                .param("t", tenant).param("r", role).param("c", "lect-" + id.toString().substring(0, 8)).update();
        base.sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) VALUES (:t, :r, 'identite.lire')")
                .param("t", tenant).param("r", role).update();
        base.sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (:t, :a, :u, :r)")
                .param("t", tenant).param("a", UUID.randomUUID()).param("u", id).param("r", role).update();
        Jetons.rattacherAuDonneurDOrdre(tenant, id);
        return id;
    }

    private void reglerConnexionLocale(boolean active, int essais) throws Exception {
        envoyer(administrateur, "/api/v1/acces/connexion-locale", "{\"estActive\": " + active + ", \"essaisMaximum\": " + essais
                + ", \"verrouillageMinutes\": 15, \"validiteLienMinutes\": 15, \"longueurMinimale\": 8}").andExpect(status().isNoContent());
    }

    /** Lien posé directement en base (le courriel n'est pas lu par l'essai) ; rend le jeton en clair. */
    private String lien(UUID compte, Instant expireLe) throws NoSuchAlgorithmException {
        String jeton = (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "").substring(0, 43);
        String empreinte = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.US_ASCII)));
        proprietaire().sql("DELETE FROM identite.lien_reinitialisation WHERE locataire_id = :t AND utilisateur_id = :u")
                .param("t", tenant).param("u", compte).update();
        proprietaire().sql("INSERT INTO identite.lien_reinitialisation (locataire_id, empreinte, utilisateur_id, emis_le, expire_le) "
                        + "VALUES (:t, :e, :u, :emis, :expire)").param("t", tenant).param("e", empreinte).param("u", compte)
                .param("emis", Timestamp.from(expireLe.minus(Duration.ofMinutes(30))))
                .param("expire", Timestamp.from(expireLe)).update();
        return jeton;
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions publier(String chemin, String corps) throws Exception {
        return mvc.perform(post(RACINE + chemin).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions definir(String code, String jeton, String motDePasse) throws Exception {
        return publier("/mot-de-passe", "{\"organisation\": \"" + code + "\", \"jeton\": \"" + jeton + "\", \"motDePasse\": \""
                + motDePasse + "\"}");
    }

    private ResultActions connecter(String code, String identifiant, String motDePasse) throws Exception {
        return publier("/sessions", "{\"organisation\": \"" + code + "\", \"identifiant\": \"" + identifiant + "\", \"motDePasse\": \""
                + motDePasse + "\"}");
    }

    private String session() throws Exception {
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), BON).andExpect(status().isNoContent());
        return "Bearer " + JsonPath.read(connecter(organisation, sujet, BON).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.jeton");
    }

    @Test
    void doitOuvrirUneSessionDontLesPermissionsSontResoluesCoteServeur() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitRefuserAUneSessionLocaleUneRouteDontElleNAPasLaPermission() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"inconnue, SUJET, Hopital-2026", "ORGANISATION, inconnu, Hopital-2026", "ORGANISATION, SUJET, Mauvais-2026"})
    void doitRefuserParUneReponseUniqueQuelQueSoitLeMotif(String code, String identifiant, String motDePasse) throws Exception {
        // Arrange
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), BON).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = connecter(code.replace("ORGANISATION", organisation), identifiant.replace("SUJET", sujet), motDePasse);

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
    }

    @Test
    void doitRefuserUnCompteSansMotDePasseDefiniDeLaMemeFacon() throws Exception {
        // Act
        ResultActions reponse = connecter(organisation, sujet, BON);

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
    }

    /** Compte au mot de passe défini, après douze échecs déjà consignés : le prochain impose le délai maximal (15 min). */
    private void attaquePrecedente() throws Exception {
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), BON).andExpect(status().isNoContent());
        proprietaire().sql("UPDATE identite.compte_local SET echecs_consecutifs = 12 WHERE locataire_id = :t AND utilisateur_id = :u")
                .param("t", tenant).param("u", utilisateur).update();
    }

    private Instant essaiPermisLe() {
        return proprietaire().sql("SELECT essai_permis_le FROM identite.compte_local WHERE locataire_id = :t AND utilisateur_id = :u")
                .param("t", tenant).param("u", utilisateur).query(Timestamp.class).single().toInstant();
    }

    @Test
    void doitBornerLeDelaiQuUnAttaquantImposeAuDelaiMaximalDuTenant() throws Exception {
        // Arrange
        attaquePrecedente();
        Instant avant = Instant.now();

        // Act
        ResultActions reponse = connecter(organisation, sujet, "Mauvais-2026");

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
        assertThat(essaiPermisLe()).isBetween(avant.plus(Duration.ofMinutes(15)), Instant.now().plus(Duration.ofMinutes(15)));
    }

    @Test
    void doitRefuserLeBonMotDePassePendantLeDelaiParLaMemeReponse() throws Exception {
        // Arrange
        attaquePrecedente();
        connecter(organisation, sujet, "Mauvais-2026").andExpect(status().isUnauthorized());

        // Act
        ResultActions reponse = connecter(organisation, sujet, BON);

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
    }

    @Test
    void doitRendreLaMainALaPersonneAuTermeDuDelaiBorne() throws Exception {
        // Arrange
        attaquePrecedente();
        connecter(organisation, sujet, "Mauvais-2026").andExpect(status().isUnauthorized());
        proprietaire().sql("UPDATE identite.compte_local SET essai_permis_le = now() - interval '1 second' WHERE locataire_id = :t "
                + "AND utilisateur_id = :u").param("t", tenant).param("u", utilisateur).update();

        // Act
        ResultActions reponse = connecter(organisation, sujet, BON);

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRemettreLeDelaiAZeroParLaReinitialisationEnLibreService() throws Exception {
        // Arrange
        attaquePrecedente();
        connecter(organisation, sujet, "Mauvais-2026").andExpect(status().isUnauthorized());
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), "Nouveau-2026").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = connecter(organisation, sujet, "Nouveau-2026");

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRefuserLaConnexionQuandLeModeLocalEstInactif() throws Exception {
        // Arrange
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), BON).andExpect(status().isNoContent());
        reglerConnexionLocale(false, 3);

        // Act
        ResultActions reponse = connecter(organisation, sujet, BON);

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
    }

    @Test
    void doitRefuserUnMotDePasseFaibleEnNommantChaqueRegle() throws Exception {
        // Act
        ResultActions reponse = definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), "faible");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(org.hamcrest.Matchers.everyItem(
                org.hamcrest.Matchers.is("motDePasse")))).andExpect(jsonPath("$.erreurs[*].code").value(org.hamcrest.Matchers.contains(
                "identite.mot-de-passe.longueur-minimale", "identite.mot-de-passe.majuscule", "identite.mot-de-passe.chiffre",
                "identite.mot-de-passe.caractere-special")));
    }

    @Test
    void doitRefuserUnLienDejaUtilise() throws Exception {
        // Arrange
        String jeton = lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15)));
        definir(organisation, jeton, BON).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = definir(organisation, jeton, "Autre-2026!");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.reinitialisation.lien-invalide"));
    }

    @Test
    void doitRefuserUnLienExpire() throws Exception {
        // Act
        ResultActions reponse = definir(organisation, lien(utilisateur, Instant.now().minus(Duration.ofMinutes(1))), BON);

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.reinitialisation.lien-invalide"));
    }

    @Test
    void doitRefuserLeLienDUnTenantPresenteAUnAutre() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();
        Jetons.inscrire(autre);
        String jeton = lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15)));

        // Act
        ResultActions reponse = definir("t-" + autre.toString().replace("-", ""), jeton, BON);

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.reinitialisation.lien-invalide"));
    }

    @Test
    void doitRevoquerLesSessionsOuvertesAuChangementDeMotDePasse() throws Exception {
        // Arrange
        String ancienne = session();
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), "Nouveau-2026").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, ancienne));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitFermerLaSessionDUnUtilisateurDesactive() throws Exception {
        // Arrange
        String ouverte = session();
        proprietaire().sql("UPDATE identite.utilisateur SET est_actif = false WHERE locataire_id = :t AND id = :u")
                .param("t", tenant).param("u", utilisateur).update();

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, ouverte));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitFermerLesSessionsLocalesQuandLeModeLocalEstDesactive() throws Exception {
        // Arrange
        String ouverte = session();
        reglerConnexionLocale(false, 3);

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, ouverte));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitCompterChaqueEchecDEssaisConcurrentsEtVerrouiller() throws Exception {
        // Arrange
        definir(organisation, lien(utilisateur, Instant.now().plus(Duration.ofMinutes(15))), BON).andExpect(status().isNoContent());
        List<Callable<Integer>> essais = Collections.nCopies(6, () -> connecter(organisation, sujet, "Mauvais-2026").andReturn()
                .getResponse().getStatus());

        // Act
        List<Future<Integer>> reponses = Executors.newFixedThreadPool(6).invokeAll(essais);

        // Assert
        assertThat(reponses).allSatisfy(reponse -> assertThat(reponse.get()).isEqualTo(401));
        assertThat(proprietaire().sql("SELECT echecs_consecutifs FROM identite.compte_local WHERE locataire_id = :t "
                + "AND utilisateur_id = :u").param("t", tenant).param("u", utilisateur).query(Integer.class).single())
                .isGreaterThanOrEqualTo(3);
    }

    @Test
    void doitJournaliserLOuvertureDuCompteSansLAdresseCourriel() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "/api/v1/acces/utilisateurs/" + utilisateur + "/compte-local",
                "{\"courriel\": \"secret-courriel@exemple.qc.ca\"}");

        // Assert
        reponse.andExpect(status().isAccepted());
        assertThat(proprietaire().sql("SELECT string_agg(contenu::text, ' ') FROM audit.entree_journal_configuration "
                + "WHERE locataire_id = :t").param("t", tenant).query(String.class).single())
                .contains(utilisateur.toString()).doesNotContain("secret-courriel");
    }

    @Test
    void doitAccepterLaDemandeDeLienSansRienRevelerEtNEmettreQuePourUnCompteReel() throws Exception {
        // Arrange
        proprietaire().sql("DELETE FROM identite.lien_reinitialisation WHERE locataire_id = :t").param("t", tenant).update();
        publier("/reinitialisations", "{\"organisation\": \"inconnue\", \"identifiant\": \"" + sujet + "\"}").andExpect(status().isAccepted());
        publier("/reinitialisations", "{\"organisation\": \"" + organisation + "\", \"identifiant\": \"inconnu\"}")
                .andExpect(status().isAccepted());

        // Act
        ResultActions reponse = publier("/reinitialisations", "{\"organisation\": \"" + organisation + "\", \"identifiant\": \"" + sujet + "\"}");

        // Assert
        reponse.andExpect(status().isAccepted());
        assertThat(proprietaire().sql("SELECT count(*) FROM identite.lien_reinitialisation WHERE locataire_id = :t").param("t", tenant)
                .query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void doitAnnoncerLaLongueurParDefautPourUneOrganisationInconnue() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(RACINE + "/politique").param("organisation", "inconnue-" + tenant.toString().substring(0, 8)));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(content().json("{\"longueurMinimale\": 8}", JsonCompareMode.STRICT));
    }

    @Test
    void doitAnnoncerLaMemeReponsePourUnTenantDontLaConnexionLocaleEstCoupee() throws Exception {
        // Arrange
        envoyer(administrateur, "/api/v1/acces/connexion-locale", "{\"estActive\": false, \"essaisMaximum\": 3, "
                + "\"verrouillageMinutes\": 15, \"validiteLienMinutes\": 15, \"longueurMinimale\": 12}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get(RACINE + "/politique").param("organisation", organisation));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(content().json("{\"longueurMinimale\": 8}", JsonCompareMode.STRICT));
    }

    /** Clés que suit le limiteur : une demande comptée depuis une origine nouvelle en ajoute. */
    private int clesSuivies() {
        return ((LimiteDebitMemoireAdaptateur) limite).clesSuivies();
    }

    @Test
    void doitRefuserUnCodeDOrganisationMalFormeAvantToutComptage() throws Exception {
        // Arrange
        int avant = clesSuivies();
        String corps = "{\"organisation\": \"pas un code!\", \"identifiant\": \"" + sujet + "\", \"motDePasse\": \"" + BON + "\"}";

        // Act
        ResultActions reponse = mvc.perform(post(RACINE + "/sessions").with(requete -> {
            requete.setRemoteAddr("198.51.100.23");
            return requete;
        }).contentType(MediaType.APPLICATION_JSON).content(corps));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("organisation"));
        assertThat(clesSuivies()).isEqualTo(avant);
    }

    @Test
    void doitRefuserUneDemandeMalFormeeSurSonChamp() throws Exception {
        // Act
        ResultActions reponse = connecter("", sujet, BON);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("organisation"));
    }

    @Test
    void doitRelireLesParametresDuTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/connexion-locale").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estActive").value(true)).andExpect(jsonPath("$.essaisMaximum").value(3));
    }

    @Test
    void doitRefuserDesParametresIncompletsSurLeurChamp() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "/api/v1/acces/connexion-locale", "{\"estActive\": true}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs.length()").value(4));
    }

    @Test
    void doitRefuserDOuvrirUnCompteQuandLeModeLocalEstInactif() throws Exception {
        // Arrange
        reglerConnexionLocale(false, 3);

        // Act
        ResultActions reponse = envoyer(administrateur, "/api/v1/acces/utilisateurs/" + utilisateur + "/compte-local",
                "{\"courriel\": \"a@exemple.qc.ca\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("identite.connexion-locale.inactive"));
    }

    @Test
    void doitReserverLAdministrationAuxAdministrateursDesAcces() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(tenant, "identite.lire");

        // Act
        ResultActions reponse = envoyer(lecteur, "/api/v1/acces/connexion-locale", "{\"estActive\": true}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }


    @Test
    void doitReserverLOuvertureDesComptesAuxAdministrateursDesAcces() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(tenant, "identite.lire");

        // Act
        ResultActions reponse = envoyer(lecteur, "/api/v1/acces/utilisateurs/" + utilisateur + "/compte-local",
                "{\"courriel\": \"a@exemple.qc.ca\"}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLaLectureDesParametresAuxLecteursDesAcces() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/connexion-locale")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(tenant, "recette.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    /** Épuise le quota de l'organisation (40 demandes par minute en essai) par la route la moins coûteuse. */
    private void epuiserLeQuotaDeLOrganisation() throws Exception {
        for (int rang = 0; rang < 40; rang++) {
            mvc.perform(get(RACINE + "/politique").param("organisation", organisation)).andExpect(status().isOk());
        }
    }

    @Test
    void doitRefuserAuDelaDuQuotaDeLOrganisationAvecRetryAfter() throws Exception {
        // Arrange
        epuiserLeQuotaDeLOrganisation();

        // Act
        ResultActions reponse = mvc.perform(get(RACINE + "/politique").param("organisation", organisation));

        // Assert
        reponse.andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("identite.connexion.debit-depasse"))
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
    }

    @Test
    void doitRepondre202ATousLesEnvoisConcurrentsDUnMemeCompte() throws Exception {
        // Arrange
        String corps = "{\"organisation\": \"" + organisation + "\", \"identifiant\": \"" + sujet + "\"}";
        proprietaire().sql("DELETE FROM identite.lien_reinitialisation WHERE locataire_id = :t").param("t", tenant).update();
        List<Callable<Integer>> demandes = Collections.nCopies(8, () -> publier("/reinitialisations", corps).andReturn().getResponse()
                .getStatus());

        // Act
        List<Future<Integer>> reponses = Executors.newFixedThreadPool(8).invokeAll(demandes);

        // Assert
        assertThat(reponses).allSatisfy(reponse -> assertThat(reponse.get()).isEqualTo(202));
        assertThat(proprietaire().sql("SELECT count(*) FROM identite.lien_reinitialisation WHERE locataire_id = :t").param("t", tenant)
                .query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void doitFermerLaSessionCoteServeurALaDeconnexion() throws Exception {
        // Arrange
        String jeton = session();
        envoyer(jeton, RACINE + "/deconnexion", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRenouvelerUneSessionLocaleJusquAuDelaiDInactiviteDuTenant() throws Exception {
        // Arrange
        String jeton = session();
        Instant avant = Instant.now();

        // Act
        ResultActions reponse = envoyer(jeton, RACINE + "/renouvellement", "{}");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.jeton").isNotEmpty());
        assertThat(Instant.parse(JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.expireLe")))
                .isBetween(avant.plus(Duration.ofMinutes(29)), Instant.now().plus(Duration.ofMinutes(31)));
    }

    @Test
    void doitReserverLeRenouvellementAUneSessionLocale() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, RACINE + "/renouvellement", "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitIsolerLaConnexionDUnMemeIdentifiantDansDeuxOrganismes() throws Exception {
        // Arrange
        String jetonIci = session();
        UUID ailleurs = UUID.randomUUID();
        Jetons.inscrire(ailleurs);
        proprietaire().sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :u, :s, "
                + "'Homonyme', true)").param("t", ailleurs).param("u", UUID.randomUUID()).param("s", sujet).update();
        proprietaire().sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, "
                + "verrouillage_minutes, validite_lien_minutes, longueur_minimale) VALUES (:t, true, 3, 15, 15, 8)")
                .param("t", ailleurs).update();

        // Act
        ResultActions reponse = connecter("t-" + ailleurs.toString().replace("-", ""), sujet, BON);

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(REFUS));
        assertThat(JsonPath.<String>read(new String(Base64.getUrlDecoder().decode(jetonIci.split("\\.")[1]), StandardCharsets.UTF_8),
                "$.locataire")).isEqualTo(tenant.toString());
    }
}

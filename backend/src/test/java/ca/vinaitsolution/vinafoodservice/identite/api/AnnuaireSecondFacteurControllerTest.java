package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AuthentificationAnnuaireFactice;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.CalculTotpAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-06 sur la chaîne réelle (PostgreSQL, RLS, sécurité, décodeur commun), l'annuaire de l'organisme étant une doublure (le LDAPS réel
 * est éprouvé par {@code AuthentificationAnnuaireLdapsTest}) : modes, connexion par l'annuaire, rôles par groupe, second facteur hors
 * réseau (défi, code de secours), enrôlement, renouvellement, déconnexion, administration de l'annuaire et des plages, journal.
 */
@Import(AnnuaireSecondFacteurControllerTest.AnnuaireDEssai.class)
class AnnuaireSecondFacteurControllerTest extends IntegrationPostgres {

    private static final String BON = "Annuaire-2026";
    private static final String GROUPE = "cn=cuisiniers,ou=groupes,dc=demo,dc=local";
    private static final String ENROLEMENT = "/api/v1/connexion/second-facteur/enrolement";
    private static final String CONFIRMATION = ENROLEMENT + "/confirmation";
    private static final String MOT_DE_PASSE_RESSAISI = "{\"motDePasse\": \"" + BON + "\"}";
    private static final AuthentificationAnnuaireFactice AD = new AuthentificationAnnuaireFactice();

    private final UUID tenant = UUID.randomUUID();
    private final String organisation = "t-" + tenant.toString().replace("-", "");
    private final String administrateur = Jetons.porteur(tenant, "identite.lire", "identite.administrer");
    private final String lecteur = Jetons.porteur(tenant, "identite.lire");
    private String sujet;
    private UUID utilisateur;
    private UUID role;

    /** L'annuaire de l'organisme, remplacé par une doublure pour ces essais de contrôleur. */
    @TestConfiguration
    static class AnnuaireDEssai {

        @Bean
        @Primary
        AuthentificationAnnuaire annuaireDEssai() {
            return AD;
        }
    }

    @BeforeEach
    void preparer() throws Exception {
        sujet = "ad-" + UUID.randomUUID().toString().substring(0, 8);
        utilisateur = UUID.randomUUID();
        role = UUID.randomUUID();
        var base = proprietaire();
        base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :id, :s, 'AD', true)")
                .param("t", tenant).param("id", utilisateur).param("s", sujet).update();
        Jetons.rattacherAuDonneurDOrdre(tenant, utilisateur);
        base.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t, :r, :c, 'Lecteur AD')")
                .param("t", tenant).param("r", role).param("c", "ad-" + role.toString().substring(0, 8)).update();
        base.sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) VALUES (:t, :r, 'identite.lire')")
                .param("t", tenant).param("r", role).update();
        AD.inscrire(sujet, BON, GROUPE);
        configurer("ldaps://annuaire.exemple.local", true, "\"0\"").andExpect(status().isNoContent());
        envoyer(administrateur, "/api/v1/acces/annuaire/groupes", "{\"groupe\": \"" + GROUPE + "\", \"roleId\": \"" + role + "\"}")
                .andExpect(status().isCreated());
        plageInterne();
    }

    private String plageInterne() throws Exception {
        return JsonPath.read(envoyer(administrateur, "/api/v1/acces/reseaux-internes", "{\"plage\": \"127.0.0.0/16\", \"libelle\": \"Local\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private void retirerLesPlages() {
        proprietaire().sql("DELETE FROM identite.plage_reseau_interne WHERE locataire_id = :t").param("t", tenant).update();
    }

    private ResultActions configurer(String url, boolean actif, String version) throws Exception {
        String corps = "{\"estActif\": " + actif + ", \"url\": \"" + url + "\", \"baseRecherche\": \"" + AnnuaireFabrique.BASE
                + "\", \"attributIdentifiant\": \"uid\", \"baseGroupes\": \"" + AnnuaireFabrique.GROUPES + "\", \"compteService\": \""
                + AnnuaireFabrique.SERVICE + "\", \"certificatAutorite\": " + tools.jackson.databind.json.JsonMapper.builder().build()
                .writeValueAsString(AnnuaireFabrique.AUTORITE.certificatPem()) + "}";
        MockHttpServletRequestBuilder requete = put("/api/v1/acces/annuaire").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions publier(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions connecter(String motDePasse) throws Exception {
        return publier("/api/v1/connexion/annuaire/sessions", "{\"organisation\": \"" + organisation + "\", \"identifiant\": \"" + sujet
                + "\", \"motDePasse\": \"" + motDePasse + "\"}");
    }

    private String session() throws Exception {
        return "Bearer " + JsonPath.read(connecter(BON).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.jeton");
    }

    /** Enrôle le second facteur depuis une session interne et rend les codes de secours. */
    private List<String> enroler() throws Exception {
        String jeton = session();
        String cle = JsonPath.read(envoyer(jeton, ENROLEMENT, MOT_DE_PASSE_RESSAISI)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.cle");
        String code = new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1).code(new SecretTotp(base32(cle.replace(" ", ""))),
                SecondFacteur.pas(Instant.now()));
        return JsonPath.read(envoyer(jeton, CONFIRMATION, "{\"code\": \"" + code + "\", \"motDePasse\": \"" + BON + "\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.codesSecours");
    }

    private static byte[] base32(String texte) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        byte[] octets = new byte[texte.length() * 5 / 8];
        int tampon = 0;
        int bits = 0;
        int rang = 0;
        for (char caractere : texte.toCharArray()) {
            tampon = (tampon << 5) | alphabet.indexOf(caractere);
            bits += 5;
            if (bits >= 8) {
                octets[rang++] = (byte) (tampon >> (bits - 8));
                bits -= 8;
            }
        }
        return octets;
    }

    private String defi() throws Exception {
        return JsonPath.read(connecter(BON).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString(), "$.defi");
    }

    private ResultActions verifier(String defi, String code) throws Exception {
        return publier("/api/v1/connexion/second-facteur", "{\"organisation\": \"" + organisation + "\", \"defi\": \"" + defi
                + "\", \"code\": \"" + code + "\"}");
    }

    @Test
    void doitAnnoncerLesModesDeLOrganisationEtLocalPourUneOrganisationInconnue() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/modes").param("organisation", organisation));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.annuaire").value(true)).andExpect(jsonPath("$.locale").value(false));
        mvc.perform(get("/api/v1/connexion/modes").param("organisation", "inconnue")).andExpect(jsonPath("$.locale").value(true))
                .andExpect(jsonPath("$.annuaire").value(false));
    }

    @Test
    void doitOuvrirUneSessionDontLesPermissionsViennentDuGroupe() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isOk());
        mvc.perform(post("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserParUneReponseUniqueUnMauvaisMotDePasse() throws Exception {
        // Act
        ResultActions reponse = connecter("Mauvais-2026");

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("identite.connexion.refusee"));
    }

    @Test
    void doitRendreIndisponibleUnAnnuaireEnPanneAvecRetryAfter() throws Exception {
        // Arrange
        AD.tomberEnPanne();

        // Act
        ResultActions reponse = connecter(BON);

        // Assert
        AD.retablir();
        reponse.andExpect(status().isServiceUnavailable()).andExpect(header().string(HttpHeaders.RETRY_AFTER, "30"))
                .andExpect(jsonPath("$.code").value("identite.annuaire.indisponible"));
    }

    @Test
    void doitExigerLEnrolementHorsReseauSansSecondFacteur() throws Exception {
        // Arrange
        retirerLesPlages();

        // Act
        ResultActions reponse = connecter(BON);

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("identite.second-facteur.enrolement-requis"));
    }

    @Test
    void doitOuvrirLaSessionHorsReseauApresUnCodeDeSecours() throws Exception {
        // Arrange
        List<String> codes = enroler();
        retirerLesPlages();
        String defi = defi();

        // Act
        ResultActions reponse = verifier(defi, codes.getFirst());

        // Assert
        String jeton = "Bearer " + JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.jeton");
        mvc.perform(get("/api/v1/connexion/second-facteur").header(HttpHeaders.AUTHORIZATION, jeton)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estActif").value(true)).andExpect(jsonPath("$.codesSecoursRestants").value(9));
        mvc.perform(post("/api/v1/connexion/locale/renouvellement").header(HttpHeaders.AUTHORIZATION, jeton)).andExpect(status().isCreated());
    }

    @Test
    void doitRefuserUnCodeFauxPuisUnDefiInconnuEtUnCodeMalForme() throws Exception {
        // Arrange
        enroler();
        retirerLesPlages();
        String defi = defi();

        // Act
        ResultActions faux = verifier(defi, "AAAAAAAAAAAAAAAA");

        // Assert
        faux.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("identite.second-facteur.code-invalide"));
        verifier("x".repeat(43), "123456").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identite.second-facteur.defi-invalide"));
        verifier(defi, "12").andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("code"));
    }

    @Test
    void doitRefuserDeRenouvelerHorsReseauUneSessionOuverteSansSecondFacteur() throws Exception {
        // Arrange
        String jeton = session();
        retirerLesPlages();

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/connexion/locale/renouvellement").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitFermerLaSessionDAnnuaireALaDeconnexion() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/connexion/locale/deconnexion").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/acces/journal-acces").header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].nature").value("DECONNEXION"));
    }

    @Test
    void doitRefuserDeuxEnrolementsEtLEnrolementAUneSessionQuiNEstPasDeLaPlateforme() throws Exception {
        // Arrange
        enroler();

        // Act
        ResultActions etranger = envoyer(lecteur, ENROLEMENT, MOT_DE_PASSE_RESSAISI);

        // Assert
        etranger.andExpect(status().isForbidden());
        envoyer(session(), ENROLEMENT, MOT_DE_PASSE_RESSAISI)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("identite.second-facteur.deja-actif"));
        envoyer(session(), CONFIRMATION, "{\"code\": \"123456\", \"motDePasse\": \"" + BON + "\"}")
                .andExpect(status().isConflict());
    }

    /** Un jeton {@code pwd} obtenu sur le réseau interne puis rejoué depuis Internet n'enrôle aucun appareil (ADR 0045). */
    @Test
    void doitRefuserLEnrolementDUnJetonPwdRejoueDepuisInternet() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions rejoue = mvc.perform(post(ENROLEMENT).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(MOT_DE_PASSE_RESSAISI).with(requete -> {
                    requete.setRemoteAddr("203.0.113.7");
                    return requete;
                }));

        // Assert
        rejoue.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("identite.second-facteur.enrolement-requis"));
        mvc.perform(post(CONFIRMATION).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"123456\", \"motDePasse\": \"" + BON + "\"}").with(requete -> {
                    requete.setRemoteAddr("203.0.113.7");
                    return requete;
                })).andExpect(status().isForbidden());
    }

    @Test
    void doitExigerLaRessaisieDuMotDePassePourEnroler() throws Exception {
        // Arrange
        String jeton = session();

        // Act
        ResultActions sansMotDePasse = envoyer(jeton, ENROLEMENT, "{}");

        // Assert
        sansMotDePasse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motDePasse"));
        envoyer(jeton, ENROLEMENT, "{\"motDePasse\": \"Mauvais-2026\"}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("identite.second-facteur.reauthentification-refusee"));
    }

    @Test
    void doitReinitialiserLeSecondFacteurParLAdministrateur() throws Exception {
        // Arrange
        enroler();

        // Act
        ResultActions reponse = mvc.perform(delete("/api/v1/acces/utilisateurs/" + utilisateur + "/second-facteur")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/acces/utilisateurs/" + utilisateur + "/second-facteur").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("identite.second-facteur.introuvable"));
        mvc.perform(delete("/api/v1/acces/utilisateurs/" + utilisateur + "/second-facteur").header(HttpHeaders.AUTHORIZATION, lecteur))
                .andExpect(status().isForbidden());
    }

    @Test
    void doitLireLAnnuaireAvecSonEtagSansJamaisLeSecret() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/annuaire").header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.url").value("ldaps://annuaire.exemple.local:636")).andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.secretServiceConfigure").value(false)).andExpect(jsonPath("$.secret").doesNotExist());
    }

    @Test
    void doitRefuserLdapEnClairUneVersionPerimeeOuAbsente() throws Exception {
        // Act
        ResultActions enClair = configurer("ldap://annuaire.exemple.local", true, "\"1\"");

        // Assert
        enClair.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("url"))
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.annuaire.url-non-chiffree"));
        configurer("ldaps://annuaire.exemple.local", true, "\"0\"").andExpect(status().isConflict());
        configurer("ldaps://annuaire.exemple.local", true, null).andExpect(status().isPreconditionRequired());
        mvc.perform(put("/api/v1/acces/annuaire").header(HttpHeaders.AUTHORIZATION, lecteur).header(HttpHeaders.IF_MATCH, "\"1\"")
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void doitListerEtRetirerLesCorrespondancesEtRefuserLesDoublonsEtLesRolesInconnus() throws Exception {
        // Arrange
        String id = JsonPath.read(mvc.perform(get("/api/v1/acces/annuaire/groupes").header(HttpHeaders.AUTHORIZATION, lecteur))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.elements[0].id");

        // Act
        ResultActions retrait = mvc.perform(delete("/api/v1/acces/annuaire/groupes/" + id).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        retrait.andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/acces/annuaire/groupes/" + id).header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isNotFound());
        envoyer(administrateur, "/api/v1/acces/annuaire/groupes", "{\"groupe\": \"" + GROUPE + "\", \"roleId\": \"" + UUID.randomUUID()
                + "\"}").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("identite.role.introuvable"));
        envoyer(administrateur, "/api/v1/acces/annuaire/groupes", "{\"groupe\": \"" + GROUPE + "\", \"roleId\": \"" + role + "\"}")
                .andExpect(status().isCreated());
        envoyer(administrateur, "/api/v1/acces/annuaire/groupes", "{\"groupe\": \"" + GROUPE + "\", \"roleId\": \"" + role + "\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void doitGererLesPlagesInternes() throws Exception {
        // Act
        ResultActions trop = envoyer(administrateur, "/api/v1/acces/reseaux-internes", "{\"plage\": \"0.0.0.0/0\", \"libelle\": \"Tout\"}");

        // Assert
        trop.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("identite.reseau.plage-trop-large"));
        envoyer(administrateur, "/api/v1/acces/reseaux-internes", "{\"plage\": \"203.0.113.0/24\", \"libelle\": \"Fournisseur\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("identite.reseau.plage-publique"));
        envoyer(administrateur, "/api/v1/acces/reseaux-internes", "{\"plage\": \"127.0.0.0/16\", \"libelle\": \"Doublon\"}")
                .andExpect(status().isConflict());
        String id = JsonPath.read(mvc.perform(get("/api/v1/acces/reseaux-internes").header(HttpHeaders.AUTHORIZATION, lecteur))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");
        mvc.perform(delete("/api/v1/acces/reseaux-internes/" + id).header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/acces/reseaux-internes/" + id).header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isNotFound());
    }

    @Test
    void doitReserverLeJournalDesAccesALAdministrateur() throws Exception {
        // Arrange
        connecter("Mauvais-2026");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/journal-acces").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].nature").value("CONNEXION_REFUSEE"))
                .andExpect(jsonPath("$.elements[0].origine").value("127.0.0.1"));
        mvc.perform(get("/api/v1/acces/journal-acces").header(HttpHeaders.AUTHORIZATION, lecteur)).andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaConnexionLocaleDUnePersonneSansCompteLocal() throws Exception {
        // Arrange
        retirerLesPlages();

        // Act
        ResultActions reponse = publier("/api/v1/connexion/locale/sessions", "{\"organisation\": \"" + organisation
                + "\", \"identifiant\": \"" + sujet + "\", \"motDePasse\": \"" + BON + "\"}");

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }
}

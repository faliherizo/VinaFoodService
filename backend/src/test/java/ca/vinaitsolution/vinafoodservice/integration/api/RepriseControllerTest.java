package ca.vinaitsolution.vinafoodservice.integration.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reprise des données de bout en bout sur PostgreSQL réel (VF-29, EF-59) : gabarits fr-CA et en-CA, dépôt validé sans rien écrire,
 * rapport par ligne et par champ, application en une transaction écrite par les commandes des modules, rejeu sans doublon, version
 * lue, refus par défaut, portée sur tout le tenant et isolation. Catalogues désignés, fournisseur et articles sont posés par leurs
 * propres routes ou par SQL : leurs parcours sont éprouvés par leurs modules.
 */
class RepriseControllerTest extends IntegrationPostgres {

    private static final String REPRISES = "/api/v1/integration/reprises";
    private static final String LOTS = REPRISES + "/lots";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String DENREES = "code;nom;categorie;unite_principale\nREP-0001;Riz basmati;VIANDES;KG\nREP-0002;Orge;INCONNUE;KG\n";

    @Autowired
    private Clock horloge;
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.reprendre", "catalogue.lire",
            "catalogue.ecrire", "referentiel.lire", "referentiel.administrer", "tarification.lire", "tarification.charger");

    @BeforeEach
    void designerLesCataloguesDuTenant() throws Exception {
        designer("catalogue.categories", catalogue("categories-denrees", "VIANDES"));
        designer("catalogue.unites", catalogue("unites-mesure", "KG"));
    }

    @Test
    void doitPublierLesTypesRepris() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(REPRISES + "/types"), administrateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].type").value(contains("denrees", "prix", "recettes", "inventaire-ouverture")))
                .andExpect(jsonPath("$[0].colonnes[3].nomEn").value("main_unit"))
                .andExpect(jsonPath("$[0].colonnes[0].obligatoire").value(true))
                .andExpect(jsonPath("$[*].accepteDateOuverture").value(contains(false, false, false, true)));
    }

    @Test
    void doitTelechargerLeGabaritDansLaLangueDeLUtilisateur() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(REPRISES + "/types/denrees/gabarit").header(HttpHeaders.ACCEPT_LANGUAGE, "en-CA"),
                administrateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("gabarit-denrees.csv")))
                .andExpect(content().string(containsString("code;name;category;main_unit")));
    }

    @Test
    void doitRendreIntrouvableLeGabaritDUnTypeInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(REPRISES + "/types/meteo/gabarit"), administrateur);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("integration.reprise.type-introuvable"));
    }

    @Test
    void doitValiderUnLotSansRienEcrireEtEnRapporterChaqueErreurSurSaColonne() throws Exception {
        // Act
        ResultActions depot = deposer("denrees", DENREES);

        // Assert
        depot.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(header().string(HttpHeaders.LOCATION, containsString(LOTS + "/")))
                .andExpect(jsonPath("$.numero").value(1)).andExpect(jsonPath("$.etat").value("VALIDE_AVEC_ERREURS"))
                .andExpect(jsonPath("$.lignes.aAppliquer").value(1)).andExpect(jsonPath("$.lignes.rejetees").value(1));
        assertThat(denrees()).isZero();
        String id = id(depot);
        envoyer(get(LOTS + "/" + id + "/lignes?statut=REJETEE"), administrateur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].numero").value(3))
                .andExpect(jsonPath("$.elements[0].erreurs[0].colonne").value("categorie"))
                .andExpect(jsonPath("$.elements[0].erreurs[0].code").value("catalogue.denree.categorie-inconnue"));
        envoyer(get(LOTS + "/" + id + "/rapport.csv"), administrateur).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("rapport-L-0001.csv")))
                .andExpect(content().string(containsString("catalogue.denree.categorie-inconnue")));
    }

    @Test
    void doitAppliquerUnLotPuisLeRejouerSansDoublon() throws Exception {
        // Arrange
        String id = id(deposer("denrees", DENREES));
        appliquer(id, "\"0\"").andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.etat").value("APPLIQUE")).andExpect(jsonPath("$.lignes.appliquees").value(1));

        // Act
        ResultActions rejeu = appliquer(id, "\"1\"");

        // Assert
        rejeu.andExpect(status().isOk()).andExpect(jsonPath("$.applications").value(2))
                .andExpect(jsonPath("$.lignes.inchangees").value(1)).andExpect(jsonPath("$.lignes.appliquees").value(0));
        assertThat(denrees()).isEqualTo(1);
        envoyer(get(LOTS), administrateur).andExpect(jsonPath("$.elements[0].id").value(id)).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitDireDejaPresentesLesDenreesDUnSecondLotIdentique() throws Exception {
        // Arrange
        appliquer(id(deposer("denrees", DENREES)), "\"0\"").andExpect(status().isOk());

        // Act
        ResultActions second = deposer("denrees", DENREES);

        // Assert
        second.andExpect(jsonPath("$.numero").value(2)).andExpect(jsonPath("$.lignes.inchangees").value(1))
                .andExpect(jsonPath("$.lignes.aAppliquer").value(0));
    }

    @Test
    void doitRefuserUneApplicationSurUneVersionDepassee() throws Exception {
        // Arrange
        String id = id(deposer("denrees", DENREES));
        appliquer(id, "\"0\"").andExpect(status().isOk());

        // Act
        ResultActions reponse = appliquer(id, "\"0\"");

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitAppliquerLesPrixDUnFournisseurParLeChargementDeTarification() throws Exception {
        // Arrange
        UUID fournisseur = fournisseurEtArticle();
        String csv = "fournisseur;code_produit;prix;en_vigueur_le\nDIST;DN-44120;89,50;" + LocalDate.now().minusDays(3) + "\n";
        String id = id(deposer("prix", csv));

        // Act
        ResultActions application = appliquer(id, "\"0\"");

        // Assert
        application.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.appliquees").value(1));
        assertThat(proprietaire().sql("SELECT count(*) FROM tarification.liste_prix WHERE fournisseur_id = :f").param("f", fournisseur)
                .query(Long.class).single()).isEqualTo(1);
        appliquer(id, "\"1\"").andExpect(jsonPath("$.lignes.inchangees").value(1));
    }

    @Test
    void doitAppliquerUnInventaireDOuverturePuisLeRejouerSansDoublerLeStock() throws Exception {
        // Arrange
        UUID site = siteEtDenree();
        String ouverture = Jetons.porteur(locataire, "integration.lire", "integration.reprendre", "inventaire.ecrire");
        String csv = "site;denree;quantite;unite;cout_unitaire;lieu;numero_lot;peremption\nCAMP-REP;REP-INV;12,5;KG;3,20;;;\n";
        String id = id(envoyer(post(LOTS + "?type=inventaire-ouverture").contentType("text/csv").content(utf8(csv)), ouverture)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.lignes.aAppliquer").value(1)));
        envoyer(post(LOTS + "/" + id + "/application").header(HttpHeaders.IF_MATCH, "\"0\""), ouverture).andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes.appliquees").value(1));

        // Act
        ResultActions rejeu = envoyer(post(LOTS + "/" + id + "/application").header(HttpHeaders.IF_MATCH, "\"1\""), ouverture);

        // Assert
        rejeu.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.inchangees").value(1));
        assertThat(proprietaire().sql("SELECT sum(quantite) FROM inventaire.mouvement WHERE locataire_id = :l AND site_id = :s "
                + "AND origine_type = 'REPRISE'").param("l", locataire).param("s", site).query(BigDecimal.class).single())
                .isEqualByComparingTo("12.5");
    }

    @Test
    void doitDaterLInventaireDOuvertureDuJourSaisiEtLeRelireAvecLeLot() throws Exception {
        // Arrange
        UUID site = siteEtDenree();
        String jour = LocalDate.now(horloge).minusDays(2).toString();
        String id = id(ouvrir(jour).andExpect(status().isCreated()).andExpect(jsonPath("$.dateOuverture").value(jour)));

        // Act
        ResultActions application = envoyer(post(LOTS + "/" + id + "/application").header(HttpHeaders.IF_MATCH, "\"0\""), ouvreur());

        // Assert
        application.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.appliquees").value(1))
                .andExpect(jsonPath("$.dateOuverture").value(jour));
        assertThat(proprietaire().sql("SELECT CAST(survenu_le AT TIME ZONE 'America/Toronto' AS text) FROM inventaire.mouvement "
                + "WHERE locataire_id = :l AND site_id = :s").param("l", locataire).param("s", site).query(String.class).single())
                .isEqualTo(jour + " 00:00:00");
    }

    @Test
    void doitRefuserUneDateDOuvertureFutureOuIllisibleSurSonChamp() throws Exception {
        // Act
        ResultActions future = ouvrir(LocalDate.now(horloge).plusDays(1).toString());

        // Assert
        future.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("dateOuverture"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.reprise.date-ouverture.future"));
        ouvrir("hier").andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("dateOuverture"))
                .andExpect(jsonPath("$.erreurs[0].code").value("commun.validation.format-invalide"));
        envoyer(get(LOTS), administrateur).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserUneDateDOuvertureAUnTypeQuiNeSeDatePas() throws Exception {
        // Act
        ResultActions reponse = deposer("denrees&dateOuverture=2026-12-01", DENREES);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.reprise.date-ouverture.sans-objet"));
    }

    @Test
    void doitTenirPourInconnuLeSiteDUnInventaireDOuvertureSansPermissionDEcrireLInventaire() throws Exception {
        // Arrange
        siteEtDenree();
        String csv = "site;denree;quantite;unite;cout_unitaire;lieu;numero_lot;peremption\nCAMP-REP;REP-INV;1;KG;3;;;\n";

        // Act
        ResultActions depot = deposer("inventaire-ouverture", csv);

        // Assert
        String id = id(depot.andExpect(status().isCreated()).andExpect(jsonPath("$.lignes.rejetees").value(1)));
        envoyer(get(LOTS + "/" + id + "/lignes?statut=REJETEE"), administrateur)
                .andExpect(jsonPath("$.elements[0].erreurs[0].colonne").value("site"))
                .andExpect(jsonPath("$.elements[0].erreurs[0].code").value("inventaire.reprise.site-inconnu"));
    }

    @Test
    void doitRefuserUnFichierQuiNeSuitPasLeGabarit() throws Exception {
        // Act
        ResultActions reponse = deposer("denrees", "code_produit;prix\nA;1\n");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].code").value(hasItem("integration.fichier.entete")));
    }

    @Test
    void doitRefuserUnTypeInconnu() throws Exception {
        // Act
        ResultActions reponse = deposer("meteo", DENREES);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("integration.reprise.type-inconnu")));
    }

    @Test
    void doitRefuserUnFichierTropVolumineux() throws Exception {
        // Arrange
        String volumineux = "code;nom;categorie;unite_principale\n" + "X;".repeat(600_000);

        // Act
        ResultActions reponse = deposer("denrees", volumineux);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("integration.fichier.trop-volumineux")));
    }

    @Test
    void doitRefuserLaRepriseSansPermission() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(locataire, "integration.lire", "catalogue.lire");

        // Act
        ResultActions reponse = envoyer(post(LOTS + "?type=denrees").contentType("text/csv").content(utf8(DENREES)), lecteur);

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(get(LOTS), Jetons.porteur(locataire, "catalogue.lire")).andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaRepriseAUnePermissionLimiteeAUnSite() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(locataire, UUID.randomUUID(), "integration.lire");

        // Act
        ResultActions reponse = envoyer(get(LOTS), limite);

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("integration.reprise.portee-refusee"));
    }

    @Test
    void doitRendreIntrouvableLeLotDUnAutreTenant() throws Exception {
        // Arrange
        String id = id(deposer("denrees", DENREES));
        String autre = Jetons.porteur(UUID.randomUUID(), "integration.lire", "integration.reprendre");

        // Act
        ResultActions reponse = envoyer(get(LOTS + "/" + id), autre);

        // Assert
        reponse.andExpect(status().isNotFound());
        envoyer(get(LOTS + "/" + id + "/lignes"), autre).andExpect(status().isNotFound());
        envoyer(get(LOTS + "/" + id + "/rapport.csv"), autre).andExpect(status().isNotFound());
        envoyer(post(LOTS + "/" + id + "/application").header(HttpHeaders.IF_MATCH, "\"0\""), autre).andExpect(status().isNotFound());
    }

    @Test
    void doitLireUnLotAvecSaVersion() throws Exception {
        // Arrange
        String id = id(deposer("denrees", DENREES));

        // Act
        ResultActions reponse = envoyer(get(LOTS + "/" + id), administrateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.type").value("denrees")).andExpect(jsonPath("$.deposeLe").value(startsWith("20")));
    }

    private UUID fournisseurEtArticle() {
        UUID fournisseur = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:l, :id, 'FOURNISSEUR', "
                + "'DIST', 'Distribution Nord')").param("l", locataire).param("id", fournisseur).update();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                        + "VALUES (:l, :id, 'DN-44120', 'Poitrine de poulet', :c, :u, 'essai')").param("l", locataire).param("id", denree)
                .param("c", UUID.randomUUID()).param("u", UUID.randomUUID()).update();
        proprietaire().sql("INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, "
                        + "unite_commande_id, facteur, est_actif) VALUES (:l, :id, :d, :f, 'DN-44120', 'Caisse', :u, 12, TRUE)")
                .param("l", locataire).param("id", UUID.randomUUID()).param("d", denree).param("f", fournisseur)
                .param("u", UUID.randomUUID()).update();
        return fournisseur;
    }

    /** Site « CAMP-REP » sans mouvement et denrée « REP-INV » dont l'unité principale est le KG du catalogue désigné. */
    private UUID siteEtDenree() {
        UUID site = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) VALUES (:l, :id, "
                + "'CAMP-REP', 'Camp de reprise', DATE '2020-01-01', 'America/Toronto')").param("l", locataire).param("id", site).update();
        UUID kg = proprietaire().sql("SELECT id FROM referentiel.valeur_catalogue WHERE locataire_id = :l AND code = 'KG'")
                .param("l", locataire).query(UUID.class).single();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                        + "VALUES (:l, :id, 'REP-INV', 'Riz', :c, :u, 'essai')").param("l", locataire).param("id", UUID.randomUUID())
                .param("c", UUID.randomUUID()).param("u", kg).update();
        return site;
    }

    private String ouvreur() {
        return Jetons.porteur(locataire, "integration.lire", "integration.reprendre", "inventaire.ecrire");
    }

    private ResultActions ouvrir(String jour) throws Exception {
        String csv = "site;denree;quantite;unite;cout_unitaire;lieu;numero_lot;peremption\nCAMP-REP;REP-INV;12,5;KG;3,20;;;\n";
        return envoyer(post(LOTS + "?type=inventaire-ouverture&dateOuverture=" + jour).contentType("text/csv").content(utf8(csv)), ouvreur());
    }

    private long denrees() {
        return proprietaire().sql("SELECT count(*) FROM catalogue.denree WHERE locataire_id = :l").param("l", locataire)
                .query(Long.class).single();
    }

    private ResultActions deposer(String type, String csv) throws Exception {
        return envoyer(post(LOTS + "?type=" + type).contentType("text/csv").content(utf8(csv)), administrateur);
    }

    private ResultActions appliquer(String id, String version) throws Exception {
        return envoyer(post(LOTS + "/" + id + "/application").header(HttpHeaders.IF_MATCH, version), administrateur);
    }

    private String catalogue(String code, String valeur) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), administrateur, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \""
                + code + "\"}}"));
        idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), administrateur, "{\"code\": \"" + valeur
                + "\", \"libelles\": {\"fr-CA\": \"" + valeur + "\"}, \"effetDu\": \"2026-01-01\"}"));
        return catalogue;
    }

    private void designer(String role, String catalogue) throws Exception {
        envoyer(post("/api/v1/referentiels/designations"), administrateur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue
                + "\"}").andExpect(status().isNoContent());
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static byte[] utf8(String texte) {
        return texte.getBytes(StandardCharsets.UTF_8);
    }

    private static String id(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}

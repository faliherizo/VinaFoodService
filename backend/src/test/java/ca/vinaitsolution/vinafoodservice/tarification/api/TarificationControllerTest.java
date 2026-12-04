package ca.vinaitsolution.vinafoodservice.tarification.api;

import ca.vinaitsolution.vinafoodservice.integration.domaine.service.LecteurCsv;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prix et contrats de bout en bout sur PostgreSQL réel (VF-03, EF-09, EF-43) : chargement CSV et quarantaine, examen sous verrou
 * optimiste, prix en vigueur, contrats, accès refusés par défaut et isolation du tenant. Le fournisseur, le site et les articles
 * du catalogue sont posés par SQL : leurs propres parcours sont éprouvés par leurs modules.
 */
class TarificationControllerTest extends IntegrationPostgres {

    private static final String TARIFICATION = "/api/v1/tarification";
    private static final String LISTES = TARIFICATION + "/listes-prix";
    private static final String CONTRATS = TARIFICATION + "/contrats";
    private static final String CSV = "text/csv";
    private static final String DEUX_ARTICLES = "code_produit;prix\nDN-44120;89.50\nDN-20410;21,40\n";

    /** Dates relatives au jour de l'essai : une date d'entrée en vigueur doit rester à moins d'un an. */
    private static final LocalDate AVANT = LocalDate.now().minusDays(30);
    private static final LocalDate APRES = LocalDate.now().minusDays(2);

    private final UUID locataire = UUID.randomUUID();
    private final UUID fournisseur = UUID.randomUUID();
    private final UUID site = UUID.randomUUID();
    private final String acheteur = Jetons.porteur(locataire, "tarification.lire", "tarification.charger", "tarification.ecrire");

    @BeforeEach
    void inscrireFournisseurSiteEtArticles() {
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:l, :id, 'FOURNISSEUR', "
                + "'DIST', 'Distribution Nord')").param("l", locataire).param("id", fournisseur).update();
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) VALUES (:l, :id, 'CAMP', "
                + "'Camp', DATE '2020-01-01', 'America/Toronto')").param("l", locataire).param("id", site).update();
        article("DN-44120", "Poitrine de poulet");
        article("DN-20410", "Lait 2 %");
    }

    @Test
    void doitRendreLesFournisseursEtLesSites() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(TARIFICATION + "/references"), acheteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.fournisseurs[*].code").value(contains("DIST")))
                .andExpect(jsonPath("$.sites[*].code").value(contains("CAMP")));
    }

    @Test
    void doitAppliquerUneListeEtEnRendreLaFicheEtLesLignes() throws Exception {
        // Act
        String id = idCree(charger(DEUX_ARTICLES, AVANT));

        // Assert
        envoyer(get(LISTES + "/" + id), acheteur).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.etat").value("APPLIQUEE")).andExpect(jsonPath("$.nombreLignes").value(2))
                .andExpect(jsonPath("$.finVigueur").value(nullValue()));
        envoyer(get(LISTES + "/" + id + "/lignes"), acheteur).andExpect(jsonPath("$.elements[*].numero").value(contains(2, 3)))
                .andExpect(jsonPath("$.elements[0].designation").value("Poitrine de poulet"))
                .andExpect(jsonPath("$.elements[1].prix").value(21.4));
    }

    @Test
    void doitMettreEnQuarantaineUneVariationAuDelaDuSeuilPuisAccepterLePrix() throws Exception {
        // Arrange
        String premiere = idCree(charger(DEUX_ARTICLES, AVANT));
        String seconde = idCree(charger("code_produit;prix\nDN-44120;113.90\n", APRES));

        // Act
        ResultActions acceptation = envoyer(post(LISTES + "/" + seconde + "/lignes/2/acceptation").header(HttpHeaders.IF_MATCH, "\"0\""),
                acheteur);

        // Assert
        acceptation.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(LISTES + "/" + seconde + "/lignes?statut=ACCEPTEE"), acheteur)
                .andExpect(jsonPath("$.elements[0].ancienPrix").value(89.5)).andExpect(jsonPath("$.elements[0].variation").value(27.3));
        envoyer(get(LISTES + "/" + premiere), acheteur).andExpect(jsonPath("$.finVigueur").value(APRES.minusDays(1).toString()));
        envoyer(get(LISTES + "/" + seconde), acheteur).andExpect(jsonPath("$.etat").value("APPLIQUEE"));
    }

    @Test
    void doitRejeterAvecMotifEtRefuserUnSecondExamenSurLaVersionDepassee() throws Exception {
        // Arrange
        charger(DEUX_ARTICLES, AVANT).andExpect(status().isCreated());
        String seconde = idCree(charger("code_produit;prix\nDN-44120;200\n", APRES));
        envoyer(post(LISTES + "/" + seconde + "/lignes/2/rejet").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"motif\": \"Prix hors entente\"}").andExpect(status().isNoContent());

        // Act
        ResultActions secondExamen = envoyer(post(LISTES + "/" + seconde + "/lignes/2/acceptation")
                .header(HttpHeaders.IF_MATCH, "\"0\""), acheteur);

        // Assert
        secondExamen.andExpect(status().isConflict());
        envoyer(get(LISTES + "/" + seconde + "/lignes"), acheteur).andExpect(jsonPath("$.elements[0].motif").value("Prix hors entente"))
                .andExpect(jsonPath("$.elements[0].statut").value("REJETEE"));
    }

    @Test
    void doitRejeterEntiereUneListeDontUneLigneEstEnErreurEtLaCompterEnQuarantaine() throws Exception {
        // Act
        ResultActions chargement = charger("code_produit;prix\nDN-44120;89.50\nZZ-00000;12\nDN-20410;=1+1\n", AVANT);

        // Assert
        chargement.andExpect(status().isCreated()).andExpect(jsonPath("$.etat").value("REJETEE"))
                .andExpect(jsonPath("$.enErreur").value(2));
        envoyer(get(LISTES + "?quarantaine=true"), acheteur).andExpect(jsonPath("$.elements", hasSize(1)));
        envoyer(get(TARIFICATION + "/quarantaine"), acheteur).andExpect(jsonPath("$.listesRejetees").value(1));
        envoyer(get(LISTES + "/" + idCree(chargement) + "/lignes?statut=EN_ERREUR"), acheteur)
                .andExpect(jsonPath("$.elements[*].erreurs[0].code")
                        .value(contains("tarification.ligne.article-inconnu", "integration.ligne.formule")));
    }

    @Test
    void doitPresenterLesListesEnExamenAvantLesListesRejeteesPlusRecentes() throws Exception {
        // Arrange
        charger(DEUX_ARTICLES, AVANT).andExpect(status().isCreated());
        String enExamen = idCree(charger("code_produit;prix\nDN-44120;113.90\n", APRES));
        charger("code_produit;prix\nZZ-00000;12\n", LocalDate.now().plusDays(7)).andExpect(status().isCreated());

        // Act
        ResultActions quarantaine = envoyer(get(LISTES + "?quarantaine=true"), acheteur);

        // Assert
        quarantaine.andExpect(jsonPath("$.elements[*].etat").value(contains("EN_EXAMEN", "REJETEE")))
                .andExpect(jsonPath("$.elements[0].id").value(enExamen));
    }

    @Test
    void doitRejeterUneListeAuCaractereNulEtEnRapporterLaValeurNeutralisee() throws Exception {
        // Act
        ResultActions chargement = charger("code_produit;prix\nDN-44120;89\u0000\n", AVANT);

        // Assert
        chargement.andExpect(status().isCreated()).andExpect(jsonPath("$.etat").value("REJETEE"));
        envoyer(get(LISTES + "/" + idCree(chargement) + "/lignes?statut=EN_ERREUR"), acheteur)
                .andExpect(jsonPath("$.elements[0].erreurs[0].code").value("integration.ligne.caractere-interdit"))
                .andExpect(jsonPath("$.elements[0].prixSaisi").value("89�"));
    }

    @Test
    void doitRefuserUnFichierDePlusDUnMebioctet() throws Exception {
        // Arrange
        String volumineux = "code_produit;prix\n" + "x".repeat(LecteurCsv.TAILLE_MAXIMALE);

        // Act
        ResultActions chargement = charger(volumineux, AVANT);

        // Assert
        chargement.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("fichier"))
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.fichier.trop-volumineux"));
    }

    @Test
    void doitRefuserUnFichierVideUnTypeNonCsvEtUnFournisseurInconnu() throws Exception {
        // Act
        ResultActions vide = charger("", AVANT);

        // Assert
        vide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("integration.fichier.vide"));
        envoyer(post(LISTES + "?fournisseurId=" + fournisseur).contentType(MediaType.APPLICATION_JSON).content("{}"), acheteur)
                .andExpect(status().isUnsupportedMediaType());
        envoyer(post(LISTES + "?fournisseurId=" + UUID.randomUUID() + "&enVigueurLe=" + AVANT).contentType(CSV)
                .content(DEUX_ARTICLES), acheteur).andExpect(jsonPath("$.erreurs[0].code").value("tarification.liste.fournisseur-inconnu"));
    }

    @Test
    void doitRemplacerLeSeuilSurLaVersionLueEtExigerCetteVersion() throws Exception {
        // Act
        ResultActions remplacement = envoyer(put(TARIFICATION + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"seuilVariation\": 40}");

        // Assert
        remplacement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(TARIFICATION + "/parametres"), acheteur).andExpect(jsonPath("$.seuilVariation").value(40))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(put(TARIFICATION + "/parametres"), acheteur, "{\"seuilVariation\": 30}").andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitCreerUnContratYConvenirUnPrixEtRefuserUnNumeroDejaPris() throws Exception {
        // Arrange
        String contrat = idCree(creerContrat("CA-2026-014"));

        // Act
        ResultActions convenu = envoyer(post(CONTRATS + "/" + contrat + "/prix-convenus").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"codeProduit\": \"DN-44120\", \"prix\": 88, \"tolerance\": 2}");

        // Assert
        convenu.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(CONTRATS + "/" + contrat), acheteur).andExpect(jsonPath("$.prixConvenus[0].designation").value("Poitrine de poulet"))
                .andExpect(jsonPath("$.siteIds[0]").value(site.toString())).andExpect(jsonPath("$.nombrePrixConvenus").value(1));
        envoyer(get(CONTRATS + "?fournisseurId=" + fournisseur), acheteur).andExpect(jsonPath("$.elements[0].numero").value("CA-2026-014"))
                .andExpect(jsonPath("$.elements[0].nombrePrixConvenus").value(1));
        creerContrat("CA-2026-014").andExpect(status().isConflict());
        envoyer(get(CONTRATS + "?fournisseurId=" + UUID.randomUUID()), acheteur).andExpect(jsonPath("$.elements", hasSize(0)));
    }

    @Test
    void doitRefuserUnPrixConvenuDUnArticleInconnu() throws Exception {
        // Arrange
        String contrat = idCree(creerContrat("CA-1"));

        // Act
        ResultActions convenu = envoyer(post(CONTRATS + "/" + contrat + "/prix-convenus").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"codeProduit\": \"ZZ-1\", \"prix\": 88, \"tolerance\": 2}");

        // Assert
        convenu.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("codeProduit"));
    }

    @Test
    void doitRendre404PourLaListeOuLeContratDUnAutreTenant() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        String contrat = idCree(creerContrat("CA-2"));
        String autre = Jetons.porteur(UUID.randomUUID(), "tarification.lire");

        // Act
        ResultActions lecture = envoyer(get(LISTES + "/" + liste), autre);

        // Assert
        lecture.andExpect(status().isNotFound());
        envoyer(get(CONTRATS + "/" + contrat), autre).andExpect(status().isNotFound());
        envoyer(get(LISTES + "/" + liste + "/lignes"), autre).andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLeChargementSansPermissionEtLesEcrituresAUnChefDeSite() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(locataire, "tarification.lire");
        String chefDeSite = Jetons.porteurLimite(locataire, site, "tarification.lire", "tarification.ecrire");

        // Act
        ResultActions chargement = envoyer(post(LISTES).contentType(CSV).content(DEUX_ARTICLES), lecteur);

        // Assert
        chargement.andExpect(status().isForbidden());
        envoyer(post(CONTRATS), chefDeSite, "{}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("tarification.portee.refusee"));
        envoyer(post(CONTRATS), lecteur, "{}").andExpect(status().isForbidden());
    }

    @Test
    void doitMontrerAuFournisseurSesListes() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        String duFournisseur = rattache(fournisseur, "tarification.lire");

        // Act
        ResultActions listes = envoyer(get(LISTES), duFournisseur);

        // Assert
        listes.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].id").value(contains(liste)));
    }

    @Test
    void doitRendreUnePageVideAuFournisseurDontAucuneListeNEstChargee() throws Exception {
        // Arrange
        idCree(charger(DEUX_ARTICLES, AVANT));
        String deLAutre = rattache(partenaire("AUTRE", "FOURNISSEUR"), "tarification.lire");

        // Act
        ResultActions listes = envoyer(get(LISTES), deLAutre);

        // Assert
        listes.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRendreIntrouvableAuFournisseurLaListeDUnAutre() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        String deLAutre = rattache(partenaire("AUTRE", "FOURNISSEUR"), "tarification.lire");

        // Act
        ResultActions fiche = envoyer(get(LISTES + "/" + liste), deLAutre);

        // Assert
        fiche.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvablesAuFournisseurLesLignesDUneListeDUnAutre() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        String deLAutre = rattache(partenaire("AUTRE", "FOURNISSEUR"), "tarification.lire");

        // Act
        ResultActions lignes = envoyer(get(LISTES + "/" + liste + "/lignes"), deLAutre);

        // Assert
        lignes.andExpect(status().isNotFound());
    }

    @Test
    void doitNeCompterDansLeResumeQueLesListesDuFournisseur() throws Exception {
        // Arrange
        charger("code_produit;prix\nZZ-00000;12\n", AVANT).andExpect(status().isCreated());
        String deLAutre = rattache(partenaire("AUTRE", "FOURNISSEUR"), "tarification.lire");

        // Act
        ResultActions resume = envoyer(get(TARIFICATION + "/quarantaine"), deLAutre);

        // Assert
        resume.andExpect(status().isOk()).andExpect(jsonPath("$.listesRejetees").value(0))
                .andExpect(jsonPath("$.listesEnExamen").value(0)).andExpect(jsonPath("$.lignesEnQuarantaine").value(0));
    }

    @Test
    void doitLimiterLesReferencesDuFournisseurASonFournisseur() throws Exception {
        // Arrange
        String duFournisseur = rattache(fournisseur, "tarification.lire");

        // Act
        ResultActions references = envoyer(get(TARIFICATION + "/references"), duFournisseur);

        // Assert
        references.andExpect(jsonPath("$.perimetre").value("FOURNISSEUR")).andExpect(jsonPath("$.fournisseurs[*].code").value(contains("DIST")))
                .andExpect(jsonPath("$.sites").isEmpty());
    }

    @Test
    void doitFermerLesContratsAuFournisseur() throws Exception {
        // Arrange
        String duFournisseur = rattache(fournisseur, "tarification.lire");

        // Act
        ResultActions contrats = envoyer(get(CONTRATS), duFournisseur);

        // Assert
        contrats.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("tarification.portee.refusee"));
    }

    @Test
    void doitLaisserLeFournisseurChargerSaListe() throws Exception {
        // Arrange
        String duFournisseur = rattache(fournisseur, "tarification.lire", "tarification.charger");

        // Act
        ResultActions chargement = envoyer(post(LISTES + "?fournisseurId=" + fournisseur + "&enVigueurLe=" + APRES).contentType(CSV)
                .content(DEUX_ARTICLES.getBytes(StandardCharsets.UTF_8)), duFournisseur);

        // Assert
        chargement.andExpect(status().isCreated());
    }

    @Test
    void doitRefuserAuFournisseurLeChargementDUnAutreSansRienConserver() throws Exception {
        // Arrange
        UUID autreFournisseur = partenaire("AUTRE", "FOURNISSEUR");
        String duFournisseur = rattache(fournisseur, "tarification.lire", "tarification.charger");

        // Act
        ResultActions chargement = envoyer(post(LISTES + "?fournisseurId=" + autreFournisseur + "&enVigueurLe=" + APRES).contentType(CSV)
                .content(DEUX_ARTICLES.getBytes(StandardCharsets.UTF_8)), duFournisseur);

        // Assert
        chargement.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("tarification.portee.refusee"));
        envoyer(get(LISTES), acheteur).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserAuFournisseurRattacheUnChargementSansLaPermission() throws Exception {
        // Arrange
        String lecteur = rattache(fournisseur, "tarification.lire");

        // Act
        ResultActions chargement = envoyer(post(LISTES + "?fournisseurId=" + fournisseur + "&enVigueurLe=" + APRES).contentType(CSV)
                .content(DEUX_ARTICLES.getBytes(StandardCharsets.UTF_8)), lecteur);

        // Assert
        chargement.andExpect(status().isForbidden());
    }

    @Test
    void doitMontrerAuChefDeSiteLesListesDesFournisseursSousContratSurSonSite() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        idCree(creerContrat("CA-9"));

        // Act
        ResultActions listes = envoyer(get(LISTES), Jetons.porteurLimite(locataire, site, "tarification.lire"));

        // Assert
        listes.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].id").value(contains(liste)));
    }

    @Test
    void doitMontrerAuChefDeSiteLesContratsDeSonSite() throws Exception {
        // Arrange
        String contrat = idCree(creerContrat("CA-9"));

        // Act
        ResultActions contrats = envoyer(get(CONTRATS), Jetons.porteurLimite(locataire, site, "tarification.lire"));

        // Assert
        contrats.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].id").value(contains(contrat)));
    }

    @Test
    void doitRendreAuChefDeSiteSesSitesDansLesReferences() throws Exception {
        // Arrange
        idCree(creerContrat("CA-9"));

        // Act
        ResultActions references = envoyer(get(TARIFICATION + "/references"), Jetons.porteurLimite(locataire, site, "tarification.lire"));

        // Assert
        references.andExpect(jsonPath("$.perimetre").value("SITES")).andExpect(jsonPath("$.sites[*].code").value(contains("CAMP")))
                .andExpect(jsonPath("$.fournisseurs[*].code").value(contains("DIST")));
    }

    @Test
    void doitRendreUnePageDeListesVideAuChefDUnSiteSansContrat() throws Exception {
        // Arrange
        idCree(charger(DEUX_ARTICLES, AVANT));
        idCree(creerContrat("CA-9"));

        // Act
        ResultActions listes = envoyer(get(LISTES), chefDuChantier());

        // Assert
        listes.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRendreUnePageDeContratsVideAuChefDUnAutreSite() throws Exception {
        // Arrange
        idCree(creerContrat("CA-9"));

        // Act
        ResultActions contrats = envoyer(get(CONTRATS), chefDuChantier());

        // Assert
        contrats.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRendreIntrouvableAuChefDUnAutreSiteLaListeEtLeContrat() throws Exception {
        // Arrange
        String liste = idCree(charger(DEUX_ARTICLES, AVANT));
        String contrat = idCree(creerContrat("CA-9"));
        String chef = chefDuChantier();

        // Act
        ResultActions fiche = envoyer(get(LISTES + "/" + liste), chef);

        // Assert
        fiche.andExpect(status().isNotFound());
        envoyer(get(CONTRATS + "/" + contrat), chef).andExpect(status().isNotFound());
    }

    @Test
    void doitNeCompterAucuneListeDansLeResumeDuChefDUnSiteSansContrat() throws Exception {
        // Arrange
        charger("code_produit;prix\nZZ-00000;12\n", AVANT).andExpect(status().isCreated());
        idCree(creerContrat("CA-9"));

        // Act
        ResultActions resume = envoyer(get(TARIFICATION + "/quarantaine"), chefDuChantier());

        // Assert
        resume.andExpect(status().isOk()).andExpect(jsonPath("$.listesRejetees").value(0));
    }

    /** Jeton d'un chef de site limité à un chantier qu'aucun contrat ne dessert. */
    private String chefDuChantier() {
        UUID chantier = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) VALUES (:l, :id, "
                + "'CHANTIER', 'Chantier', DATE '2020-01-01', 'America/Toronto')").param("l", locataire).param("id", chantier).update();
        return Jetons.porteurLimite(locataire, chantier, "tarification.lire");
    }

    private UUID partenaire(String code, String nature) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:l, :id, :nature, :code, "
                + ":code)").param("l", locataire).param("id", id).param("nature", nature).param("code", code).update();
        return id;
    }

    /** Jeton d'un utilisateur doté de ces permissions et rattaché à cette organisation partenaire (VF-01c). */
    private String rattache(UUID organisation, String... permissions) {
        String jeton = Jetons.porteur(locataire, permissions);
        proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id) "
                        + "SELECT locataire_id, id, :p FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s")
                .param("l", locataire).param("p", organisation).param("s", Jetons.sujet(permissions)).update();
        return jeton;
    }

    private void article(String code, String nom) {
        UUID denree = UUID.randomUUID();
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par) "
                        + "VALUES (:l, :id, :code, :nom, :c, :u, 'essai')").param("l", locataire).param("id", denree).param("code", code)
                .param("nom", nom).param("c", UUID.randomUUID()).param("u", UUID.randomUUID()).update();
        proprietaire().sql("INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, "
                        + "unite_commande_id, facteur, est_actif) VALUES (:l, :id, :d, :f, :code, 'Caisse', :u, 12, TRUE)")
                .param("l", locataire).param("id", UUID.randomUUID()).param("d", denree).param("f", fournisseur).param("code", code)
                .param("u", UUID.randomUUID()).update();
    }

    private ResultActions charger(String csv, LocalDate enVigueurLe) throws Exception {
        return envoyer(post(LISTES + "?fournisseurId=" + fournisseur + "&enVigueurLe=" + enVigueurLe).contentType(CSV)
                .content(csv.getBytes(StandardCharsets.UTF_8)), acheteur);
    }

    private ResultActions creerContrat(String numero) throws Exception {
        return envoyer(post(CONTRATS), acheteur, "{\"fournisseurId\": \"" + fournisseur + "\", \"numero\": \"" + numero
                + "\", \"debut\": \"2026-01-01\", \"fin\": \"2027-12-31\", \"siteIds\": [\"" + site + "\"]}");
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}

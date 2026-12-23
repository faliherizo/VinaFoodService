package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Part du budget du prestataire, de bout en bout sur PostgreSQL (VF-75 ; ADR 0195) : la personne d'un prestataire, rattachée en base à
 * son organisation, ne voit sur un site partagé avec son prédécesseur que ses budgets et les écritures que leurs périodes couvrent ;
 * l'autre prestataire et le donneur d'ordre gardent chacun leur vue.
 */
class PartDuPrestataireControllerTest extends IntegrationPostgres {

    private static final String BUDGETS = "/api/v1/finance/budgets";
    private static final String[] LECTURE = {"finance.budget.lire"};
    private static final String PREVISIONNEL = BUDGETS + "/previsionnel";
    private static final String[] SAISIE_PREVISIONNEL = {"finance.budget.lire", "finance.previsionnel.saisir"};

    @Autowired
    private JournalRepository journal;

    @Autowired
    private BudgetsPilotage budgetsPilotage;

    @Autowired
    private BudgetRepository budgets;

    @Autowired
    private FactureRepository factures;

    @Autowired
    private PrevisionnelRepository previsionnels;

    private CoutJeuEssai jeu;
    private LocataireId locataire;
    private UUID sortant;
    private UUID entrant;
    private String budgetSortant;
    private String budgetEntrant;

    /** Le sortant dessert l'autre site jusqu'au 1er juillet exclu, l'entrant depuis ; un budget approuvé chacun ; 300 $ puis 700 $. */
    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
        sortant = affecter("SAVEURS", "Saveurs du Nord", "2020-01-01", "2026-07-01");
        entrant = affecter("RELEVE", "Cuisine de la relève", "2026-07-01", null);
        String gestion = Jetons.porteur(jeu.locataire, "finance.budget.lire", "finance.budget.saisir");
        String approbation = Jetons.porteur(jeu.locataire, "finance.budget.lire", "finance.budget.approuver");
        budgetSortant = idCree(envoyer(post(BUDGETS), gestion, semestres(sortant, "3000", "0")));
        budgetEntrant = idCree(envoyer(post(BUDGETS), gestion, semestres(entrant, "0", "6000")));
        for (String budget : List.of(budgetSortant, budgetEntrant)) {
            envoyer(post(BUDGETS + "/" + budget + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), approbation)
                    .andExpect(status().isNoContent());
        }
        journal.inscrire(locataire, List.of(ecriture(LocalDate.of(2026, 3, 2), "300"), ecriture(LocalDate.of(2026, 9, 1), "700")));
    }

    @AfterEach
    void oublierLaSession() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitNeListerAuPrestataireQueSonBudget() throws Exception {
        // Act
        ResultActions liste = envoyer(get(BUDGETS).param("exercice", "2026"), rattache(entrant));

        // Assert
        liste.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(budgetEntrant))
                .andExpect(jsonPath("$.elements[0].prestataireNom").value("Cuisine de la relève"));
    }

    @Test
    void doitRendreIntrouvableAuPrestataireLeBudgetDeSonPredecesseur() throws Exception {
        // Act
        ResultActions detail = envoyer(get(BUDGETS + "/" + budgetSortant), rattache(entrant));

        // Assert
        detail.andExpect(status().isNotFound());
    }

    @Test
    void doitMesurerPourLePrestataireSaSeulePart() throws Exception {
        // Act
        ResultActions consommation = envoyer(get(BUDGETS + "/consommation").param("exercice", "2026")
                .param("frequence", "ANNUELLE"), rattache(entrant));

        // Assert
        consommation.andExpect(status().isOk())
                .andExpect(jsonPath("$.sites", hasSize(1)))
                .andExpect(jsonPath("$.sites[0].budgetId").value(budgetEntrant))
                .andExpect(jsonPath("$.sites[0].realise").value(700.0))
                .andExpect(jsonPath("$.sites[0].parts", hasSize(1)))
                .andExpect(jsonPath("$.sites[0].nonAttribueRealise").value(0.0))
                .andExpect(jsonPath("$.indicateurs.realise").value(700.0))
                .andExpect(jsonPath("$.periodes[0].realise").value(700.0));
    }

    @Test
    void doitGarderAuDonneurDOrdreLaConsommationDuSiteEntier() throws Exception {
        // Act
        ResultActions consommation = envoyer(get(BUDGETS + "/consommation").param("exercice", "2026"),
                Jetons.porteur(jeu.locataire, LECTURE));

        // Assert
        consommation.andExpect(status().isOk())
                .andExpect(jsonPath("$.sites[?(@.siteId == '" + jeu.autreSite + "')].realise").value(1000.0))
                .andExpect(jsonPath("$.sites[?(@.siteId == '" + jeu.autreSite + "')].parts[*]", hasSize(2)));
    }

    @Test
    void doitNeListerAuPrestataireQueLesEcrituresDeSaPeriode() throws Exception {
        // Act
        ResultActions ecritures = envoyer(get(BUDGETS + "/ecritures").param("exercice", "2026"), rattache(entrant));

        // Assert
        ecritures.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].date").value("2026-09-01"));
    }

    @Test
    void doitPublierAuPilotageLaSeulePartDuPrestataireDeLaRequete() {
        // Arrange
        TestingAuthenticationToken session = new TestingAuthenticationToken("sujet", "jeton");
        session.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("finance.budget.lire", Set.of(jeu.autreSite)))
                .rattacheesAuPrestataire(entrant));
        SecurityContextHolder.getContext().setAuthentication(session);

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).singleElement().satisfies(vue -> {
            assertThat(vue.budgetId()).hasToString(budgetEntrant);
            assertThat(vue.montants().budgetAnnuel()).isEqualByComparingTo("36000");
            assertThat(vue.montants().realise()).isEqualByComparingTo("700");
            assertThat(vue.partDe()).contains(entrant);
        });
    }

    @Test
    void doitNePublierAuPilotageAucunSiteOuLePrestataireDeLaRequeteNAAucunBudget() {
        // Arrange
        TestingAuthenticationToken session = new TestingAuthenticationToken("sujet", "jeton");
        session.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("finance.budget.lire", Set.of(jeu.autreSite)))
                .rattacheesAuPrestataire(UUID.randomUUID()));
        SecurityContextHolder.getContext().setAuthentication(session);

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitNeRienPublierAuPilotageSansPermissionsResoluesDansLaRequete() {
        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitNeRienPublierAuPilotageAUnFournisseur() {
        // Arrange
        sous(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).rattacheesAuFournisseur(UUID.randomUUID()));

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitPublierAuPilotageLeSiteEntierAuDonneurDOrdre() {
        // Arrange
        sous(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).duDonneurDOrdre());

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).singleElement().satisfies(vue -> {
            assertThat(vue.montants().budgetAnnuel()).isEqualByComparingTo("54000");
            assertThat(vue.montants().realise()).isEqualByComparingTo("1000");
            assertThat(vue.partDe()).isEmpty();
        });
    }

    @Test
    void doitNePublierAuPilotageAucunBudgetDUnSiteNonDemande() {
        // Arrange
        TestingAuthenticationToken session = new TestingAuthenticationToken("sujet", "jeton");
        session.setDetails(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).rattacheesAuPrestataire(entrant));
        SecurityContextHolder.getContext().setAuthentication(session);

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(UUID.randomUUID()),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitTaireAuPilotageLeBudgetEncoreEnBrouillon() {
        // Arrange
        sous(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).duDonneurDOrdre());
        budgets.ajouter(BudgetsFabrique.brouillon(locataire, new SiteId(jeu.autreSite)));

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).singleElement().satisfies(vue -> assertThat(vue.montants().budgetAnnuel())
                .isEqualByComparingTo("54000"));
    }

    @Test
    void doitNeListerAuPrestataireQueLesComptesAPayerDeSaPeriode() throws Exception {
        // Arrange
        factures.ajouter(facture("F-2026-0301", LocalDate.of(2026, 3, 2)));
        factures.ajouter(facture("F-2026-0901", LocalDate.of(2026, 9, 1)));

        // Act
        ResultActions comptes = envoyer(get(BUDGETS + "/comptes-a-payer").param("exercice", "2026"), rattache(entrant));

        // Assert
        comptes.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].numero").value("F-2026-0901"));
    }

    @Test
    void doitRefuserLaListeDesBudgetsAUnUtilisateurDUnFournisseur() throws Exception {
        // Arrange
        String jeton = rattache(partenaire("FOURNISSEUR", "FOUR", "Fournitures du Nord"), LECTURE);

        // Act
        ResultActions reponse = envoyer(get(BUDGETS).param("exercice", "2026"), jeton);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLeDetailDUnBudgetAUnUtilisateurDUnFournisseur() throws Exception {
        // Arrange
        String jeton = rattache(partenaire("FOURNISSEUR", "FOUR", "Fournitures du Nord"), LECTURE);

        // Act
        ResultActions reponse = envoyer(get(BUDGETS + "/" + budgetEntrant), jeton);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaConsommationAUnUtilisateurDUnFournisseur() throws Exception {
        // Arrange
        String jeton = rattache(partenaire("FOURNISSEUR", "FOUR", "Fournitures du Nord"), LECTURE);

        // Act
        ResultActions reponse = envoyer(get(BUDGETS + "/consommation").param("exercice", "2026"), jeton);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitNeMontrerAuPrestataireEntrantQueSaSaisieDeLaSemaineDeTransition() throws Exception {
        // Arrange
        saisirLaSemaineDeTransition();

        // Act
        ResultActions reponse = envoyer(semaine27(), rattache(entrant, SAISIE_PREVISIONNEL));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.semaines[5].saisi").value(400.0));
    }

    @Test
    void doitMontrerAuDonneurDOrdreLaSommeDesSaisiesDesPrestatairesDeLaSemaineDeTransition() throws Exception {
        // Arrange
        saisirLaSemaineDeTransition();

        // Act
        ResultActions reponse = envoyer(semaine27(), Jetons.porteur(jeu.locataire, LECTURE));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.semaines[5].saisi").value(1300.0));
    }

    /**
     * Semaine 27 du site partagé : 900 $ saisis par le sortant le 30 juin, quand il desservait le site, puis 400 $ par l'entrant par
     * l'API. Le sortant ne dessert plus le site au jour : il n'a plus de portée (403) et sa saisie est inscrite par le registre.
     */
    private void saisirLaSemaineDeTransition() throws Exception {
        envoyer(put(PREVISIONNEL + "/" + jeu.autreSite + "/2026-W27"), rattache(entrant, SAISIE_PREVISIONNEL), "{\"montant\": 400}")
                .andExpect(status().isNoContent());
        previsionnels.inscrire(locataire, new PrevisionnelSaisi(new SiteId(jeu.autreSite), SemaineIso.lire("2026-W27"),
                new BigDecimal("900"), new Acte(new Acteur("gerant-sortant"), Instant.parse("2026-06-30T12:00:00Z")),
                Optional.of(new PrestataireId(sortant))));
    }

    @Test
    void doitRendreIntrouvableAuPrestataireLaSaisieDUneSemaineOuIlNeDessertPasLeSite() throws Exception {
        // Act
        ResultActions saisie = envoyer(put(PREVISIONNEL + "/" + jeu.autreSite + "/2026-W25"), rattache(entrant, SAISIE_PREVISIONNEL),
                "{\"montant\": 900}");

        // Assert
        saisie.andExpect(status().isNotFound());
    }

    @Test
    void doitTaireAuPrestataireDUnAutreTenantLesBudgetsDeCeTenant() throws Exception {
        // Act
        ResultActions detail = envoyer(get(BUDGETS + "/" + budgetEntrant), Jetons.porteur(UUID.randomUUID(), LECTURE));

        // Assert
        detail.andExpect(status().isNotFound());
    }

    /** Jeton d'une personne rattachée à ce prestataire (appartenance en base, résolue à chaque requête par `identite`). */
    private String rattache(UUID partenaire) {
        return rattache(partenaire, LECTURE);
    }

    /** Jeton d'une personne de ces permissions, rattachée à cette organisation partenaire. */
    private String rattache(UUID partenaire, String... permissions) {
        String jeton = Jetons.porteur(jeu.locataire, permissions);
        proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id) "
                        + "SELECT locataire_id, id, :p FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s "
                        + "ON CONFLICT (locataire_id, utilisateur_id) DO UPDATE SET partenaire_id = :p")
                .param("l", jeu.locataire).param("p", partenaire).param("s", Jetons.sujet(permissions)).update();
        return jeton;
    }

    private UUID affecter(String code, String nom, String debut, String fin) {
        UUID partenaire = partenaire("PRESTATAIRE", code, nom);
        proprietaire().sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut, fin)
                VALUES (:t, :id, :p, :site, CAST(:debut AS DATE), CAST(:fin AS DATE))
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("p", partenaire).param("site", jeu.autreSite)
                .param("debut", debut).param("fin", fin).update();
        return partenaire;
    }

    private UUID partenaire(String nature, String code, String nom) {
        UUID partenaire = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, :nature, :code, :nom)
                """).param("t", jeu.locataire).param("id", partenaire).param("nature", nature).param("code", code).param("nom", nom).update();
        return partenaire;
    }

    /** La personne de la requête, pour les lectures publiées hors d'une requête HTTP. */
    private static void sous(PermissionsEffectivesVue permissions) {
        TestingAuthenticationToken session = new TestingAuthenticationToken("sujet", "jeton");
        session.setDetails(permissions);
        SecurityContextHolder.getContext().setAuthentication(session);
    }

    private MockHttpServletRequestBuilder semaine27() {
        return get(PREVISIONNEL).param("semaine", "2026-W27").param("siteId", jeu.autreSite.toString());
    }

    private FactureFournisseur facture(String numero, LocalDate emission) {
        return ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete(numero, emission, new ControlePrixFabrique.Destination(
                new FournisseurId(UUID.randomUUID()), new SiteId(jeu.autreSite))), List.of(ControlePrixFabrique.ligne(
                ControlePrixFabrique.denree(), "3", "92")));
    }

    private String semestres(UUID partenaire, String premier, String second) {
        return """
                {"siteId": "%s", "prestataireId": "%s", "exercice": 2026, "montants": [%s, %s]}
                """.formatted(jeu.autreSite, partenaire, String.join(", ", Collections.nCopies(6, premier)),
                String.join(", ", Collections.nCopies(6, second)));
    }

    private Ecriture ecriture(LocalDate jour, String montant) {
        return BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(new SiteId(jeu.autreSite), jour), NatureEcriture.COMPTE_A_PAYER,
                montant);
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

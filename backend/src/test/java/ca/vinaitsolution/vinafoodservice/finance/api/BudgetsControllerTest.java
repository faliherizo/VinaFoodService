package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ConsommationBudgetsPubliee;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationBudgetPublieeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.UUID;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Budgets de bout en bout sur PostgreSQL réel (VF-22, EF-51 à EF-53) : saisie, approbation par une autre personne et révision d'un
 * budget, imputation des achats, factures, charges internes et demandes par les abonnés, consommation mesurée, débours, prévisionnel
 * hebdomadaire, seuils, portée d'organisation et refus par défaut.
 */
class BudgetsControllerTest extends IntegrationPostgres {

    private static final String FINANCE = "/api/v1/finance";
    private static final String BUDGETS = FINANCE + "/budgets";
    private static final String EXERCICE = "2026";
    private static final String COMMANDE = "C-2026-0201";

    @Autowired
    private ApplicationEventPublisher evenements;

    @Autowired
    private BudgetsPilotage budgetsPilotage;

    @Autowired
    private ConsommationBudgetsPubliee consommationsPubliees;

    private CoutJeuEssai jeu;
    private LocataireId locataire;
    private UUID prestataire;
    private String gestion;
    private String approbation;
    private String lecteur;
    private String gerant;
    private String ailleurs;
    private String acheteur;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
        gestion = Jetons.porteur(jeu.locataire, "finance.budget.lire", "finance.budget.saisir", "finance.parametrer");
        approbation = Jetons.porteur(jeu.locataire, "finance.budget.lire", "finance.budget.approuver");
        lecteur = Jetons.porteur(jeu.locataire, "finance.budget.lire");
        gerant = Jetons.porteurLimite(jeu.locataire, jeu.site, "finance.budget.lire", "finance.previsionnel.saisir");
        ailleurs = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "finance.budget.lire", "finance.budget.saisir");
        acheteur = Jetons.porteur(jeu.locataire, "finance.controle.lire", "finance.controle.saisir");
        prestataire = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom)
                VALUES (:t, :id, 'PRESTATAIRE', 'CUISINE', 'Cuisine boréale')
                """).param("t", jeu.locataire).param("id", prestataire).update();
        proprietaire().sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut)
                VALUES (:t, :id, :p, :site, DATE '2020-01-01')
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("p", prestataire).param("site", jeu.site).update();
    }

    private String budget(String exercice, String montant) {
        return """
                {"siteId": "%s", "prestataireId": "%s", "exercice": %s, "montants": [%s]}
                """.formatted(jeu.site, prestataire, exercice, String.join(", ", Collections.nCopies(12, montant)));
    }

    @Test
    void doitSaisirApprouverParUneAutrePersonnePuisReviserUnBudget() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(BUDGETS), gestion, budget(EXERCICE, "10000"))
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(BUDGETS + "/"))));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), Jetons.porteur(jeu.locataire,
                "finance.budget.lire", "finance.budget.saisir", "finance.parametrer", "finance.budget.approuver"))
                .andExpect(status().isNoContent());

        // Act
        ResultActions detail = envoyer(get(BUDGETS + "/" + id), lecteur);

        // Assert
        detail.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.budget.etat").value("APPROUVE"))
                .andExpect(jsonPath("$.budget.siteNom").value("CAMP"))
                .andExpect(jsonPath("$.budget.prestataireNom").value("Cuisine boréale"))
                .andExpect(jsonPath("$.budget.montantAnnuel").value(120000.0))
                .andExpect(jsonPath("$.montantsApprouves", hasSize(12)))
                .andExpect(jsonPath("$.revisions[0].approuveePar").isString());
        envoyer(put(BUDGETS + "/" + id).header(HttpHeaders.IF_MATCH, "\"1\""), gestion, "{\"montants\": [%s]}"
                .formatted(String.join(", ", Collections.nCopies(12, "11000")))).andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        envoyer(get(BUDGETS).param("exercice", EXERCICE).param("etat", "BROUILLON"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].revision").value(2))
                .andExpect(jsonPath("$.elements[0].revisionApprouvee").value(1));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"2\""), gestion)
                .andExpect(status().isForbidden());
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"2\""), approbation)
                .andExpect(status().isNoContent());
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"3\""), approbation)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.budget.transition-invalide"));
    }

    @Test
    void doitRefuserQueLAuteurApprouveSaPropreRevision() throws Exception {
        // Arrange
        String auteur = Jetons.porteur(jeu.locataire, "finance.budget.lire", "finance.budget.saisir", "finance.budget.approuver");
        String id = idCree(envoyer(post(BUDGETS), auteur, budget(EXERCICE, "10000")));

        // Act
        ResultActions approbationParLAuteur = envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), auteur);

        // Assert
        approbationParLAuteur.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.budget.approbation-par-l-auteur"));
        envoyer(post(BUDGETS + "/" + id + "/approbation"), approbation).andExpect(status().isPreconditionRequired());
        envoyer(put(BUDGETS + "/" + id).header(HttpHeaders.IF_MATCH, "\"7\""), gestion, budget(EXERCICE, "1"))
                .andExpect(status().isConflict());
        envoyer(post(BUDGETS), gestion, budget(EXERCICE, "1")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("finance.budget.deja-saisi"));
    }

    private UUID affecter(String code, String nom, String debut, String fin) {
        UUID partenaire = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, 'PRESTATAIRE', :code, :nom)
                """).param("t", jeu.locataire).param("id", partenaire).param("code", code).param("nom", nom).update();
        proprietaire().sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut, fin)
                VALUES (:t, :id, :p, :site, CAST(:debut AS DATE), CAST(:fin AS DATE))
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("p", partenaire).param("site", jeu.autreSite)
                .param("debut", debut).param("fin", fin).update();
        return partenaire;
    }

    private String semestres(UUID partenaire, String premier, String second, String periode) {
        return """
                {"siteId": "%s", "prestataireId": "%s", "exercice": 2026, "montants": [%s, %s]%s}
                """.formatted(jeu.autreSite, partenaire, String.join(", ", Collections.nCopies(6, premier)),
                String.join(", ", Collections.nCopies(6, second)), periode);
    }

    @Test
    void doitTenirUnBudgetParPrestataireSurSaPeriodeDeServiceEtPublierSaPart() throws Exception {
        // Arrange
        UUID sortant = affecter("SAVEURS", "Saveurs du Nord", "2020-01-01", "2026-07-01");
        UUID entrant = affecter("RELEVE", "Cuisine de la relève", "2026-07-01", null);
        envoyer(post(BUDGETS), gestion, semestres(sortant, "3000", "3000", "")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'montants[6]')].code").value("finance.budget.mois-hors-periode"));
        envoyer(post(BUDGETS), gestion, semestres(sortant, "3000", "0", "")).andExpect(status().isCreated());
        envoyer(post(BUDGETS), gestion, semestres(entrant, "0", "6000", ", \"du\": \"2026-06-15\"")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("du"))
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.budget.periodes-chevauchantes"));
        envoyer(post(BUDGETS), gestion, semestres(entrant, "0", "6000", ", \"du\": \"2026-08-01\", \"au\": \"2026-07-01\""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("finance.budget.periode-invalide"));

        // Act
        envoyer(post(BUDGETS), gestion, semestres(entrant, "0", "6000", "")).andExpect(status().isCreated());

        // Assert
        envoyer(get(BUDGETS).param("exercice", EXERCICE).param("siteId", jeu.autreSite.toString()), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].prestataireNom").value("Saveurs du Nord"))
                .andExpect(jsonPath("$.elements[0].periodeDu").value("2026-01-01"))
                .andExpect(jsonPath("$.elements[0].periodeAu").value("2026-06-30"))
                .andExpect(jsonPath("$.elements[1].periodeDu").value("2026-07-01"))
                .andExpect(jsonPath("$.elements[1].periodeAu").value("2026-12-31"));
        envoyer(get(BUDGETS + "/consommation").param("exercice", EXERCICE).param("siteId", jeu.autreSite.toString()), lecteur)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sites[0].parts", hasSize(2)))
                .andExpect(jsonPath("$.sites[0].parts[0].prestataireNom").value("Saveurs du Nord"))
                .andExpect(jsonPath("$.sites[0].parts[0].au").value("2026-06-30"))
                .andExpect(jsonPath("$.sites[0].parts[1].du").value("2026-07-01"))
                .andExpect(jsonPath("$.sites[0].nonAttribueRealise").value(0.0));
    }

    @Test
    void doitNommerChaqueChampInvalideDUnBudget() throws Exception {
        // Act
        ResultActions saisie = envoyer(post(BUDGETS), gestion, """
                {"siteId": "%s", "prestataireId": "%s", "exercice": 1999, "montants": [1, 2]}
                """.formatted(jeu.site, UUID.randomUUID()));

        // Assert
        saisie.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'exercice')].code").value("finance.budget.exercice-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'montants')].code").value("finance.budget.montants-invalides"));
        envoyer(post(BUDGETS), gestion, budget(EXERCICE, "1").replace(prestataire.toString(), UUID.randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'prestataireId')].code").value("finance.budget.prestataire-non-affecte"));
        envoyer(post(BUDGETS), gestion, "{}").andExpect(status().isBadRequest());
        envoyer(post(BUDGETS), ailleurs, budget(EXERCICE, "1")).andExpect(status().isNotFound());
        envoyer(get(BUDGETS).param("etat", "OUVERT"), lecteur).andExpect(status().isBadRequest());
        envoyer(get(BUDGETS + "/" + UUID.randomUUID()), lecteur).andExpect(status().isNotFound());
    }

    @Test
    void doitImputerLesFaitsDAchatEtDeFinanceEtMesurerLaConsommation() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(BUDGETS), gestion, budget(EXERCICE, "100")));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), approbation)
                .andExpect(status().isNoContent());
        imputerUnAchatFactureEtDebourse();

        // Act
        ResultActions consommation = envoyer(get(BUDGETS + "/consommation").param("exercice", EXERCICE).param("siteId",
                jeu.site.toString()).param("frequence", "TRIMESTRIELLE"), lecteur);

        // Assert
        consommation.andExpect(status().isOk())
                .andExpect(jsonPath("$.exercice").value(2026)).andExpect(jsonPath("$.frequence").value("TRIMESTRIELLE"))
                .andExpect(jsonPath("$.periodes", hasSize(4)))
                .andExpect(jsonPath("$.indicateurs.budgetAnnuel").value(1200.0))
                .andExpect(jsonPath("$.indicateurs.realise").value(278.0))
                .andExpect(jsonPath("$.indicateurs.engage").value(0.0))
                .andExpect(jsonPath("$.indicateurs.aPayer").value(169.0))
                .andExpect(jsonPath("$.indicateurs.debours").value(100.0))
                .andExpect(jsonPath("$.sites", hasSize(1)))
                .andExpect(jsonPath("$.sites[0].siteNom").value("CAMP"))
                .andExpect(jsonPath("$.sites[0].prestataireNom").value("Cuisine boréale"))
                .andExpect(jsonPath("$.sites[0].etatBudget").value("APPROUVE"));
        envoyer(get(BUDGETS + "/ecritures").param("exercice", EXERCICE).param("siteId", jeu.site.toString()), lecteur)
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(8))
                .andExpect(jsonPath("$.elements[0].siteNom").value("CAMP"));
        envoyer(get(BUDGETS + "/ecritures").param("exercice", EXERCICE).param("nature", "CHARGE_INTERNE"), lecteur)
                .andExpect(jsonPath("$.total").value(2));
        envoyer(get(BUDGETS + "/comptes-a-payer").param("exercice", EXERCICE), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].numero").value("F-2026-0201"))
                .andExpect(jsonPath("$.elements[0].montant").value(276.0))
                .andExpect(jsonPath("$.elements[0].debourse").value(100.0))
                .andExpect(jsonPath("$.elements[0].solde").value(176.0));
        envoyer(get(BUDGETS + "/references"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.porteeLimitee").value(false))
                .andExpect(jsonPath("$.prestataires[0].nom").value("Cuisine boréale"))
                .andExpect(jsonPath("$.derniereEcriture").isString())
                .andExpect(jsonPath("$.parametres.version").value(0));
    }

    @Test
    void doitPublierAuPilotageLaConsommationDuBudgetApprouveDesSitesDemandes() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(BUDGETS), gestion, budget(EXERCICE, "10")));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), approbation)
                .andExpect(status().isNoContent());
        imputerUnAchatFactureEtDebourse();
        TestingAuthenticationToken donneurDOrdre = new TestingAuthenticationToken("sujet", "jeton");
        donneurDOrdre.setDetails(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).duDonneurDOrdre());
        SecurityContextHolder.getContext().setAuthentication(donneurDOrdre);

        // Act
        List<BudgetSitePilotageVue> consommations = budgetsPilotage.consommations(locataire, Set.of(jeu.site, jeu.autreSite),
                LocalDate.of(2026, 12, 15));

        // Assert
        assertThat(consommations).singleElement().satisfies(vue -> {
            assertThat(vue.siteId()).isEqualTo(jeu.site);
            assertThat(vue.budgetId()).hasToString(id);
            assertThat(vue.exercice()).isEqualTo(2026);
            assertThat(vue.montants().budgetAnnuel()).isEqualByComparingTo("120");
            assertThat(vue.montants().realise()).isEqualByComparingTo("278");
            assertThat(vue.montants().disponible()).isNegative();
            assertThat(vue.ecart()).hasValueSatisfying(ecart -> assertThat(ecart).isPositive());
        });
        assertThat(budgetsPilotage.consommations(locataire, Set.of(jeu.site), LocalDate.of(2025, 6, 1))).isEmpty();
        assertThat(budgetsPilotage.consommations(new LocataireId(UUID.randomUUID()), Set.of(jeu.site), LocalDate.of(2026, 12, 15)))
                .isEmpty();
        assertThat(budgetsPilotage.consommations(locataire, Set.of(), LocalDate.of(2026, 12, 15))).isEmpty();
        Set<UUID> nombreux = Stream.concat(Stream.of(jeu.site), Stream.generate(UUID::randomUUID).limit(ConsommationBudgetsPubliee.SITES_MAX))
                .collect(Collectors.toSet());
        assertThat(budgetsPilotage.consommations(locataire, nombreux, LocalDate.of(2026, 12, 15))).hasSize(1);
        assertThatIllegalArgumentException().isThrownBy(() -> consommationsPubliees.consommations(locataire, nombreux,
                LocalDate.of(2026, 12, 15), new PartBudget.SiteEntier()));
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitNeRienPublierSansPartDuBudget() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(BUDGETS), gestion, budget(EXERCICE, "10")));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), approbation)
                .andExpect(status().isNoContent());

        // Act
        List<ConsommationBudgetPublieeVue> consommations = consommationsPubliees.consommations(locataire, Set.of(jeu.site),
                LocalDate.of(2026, 12, 15), new PartBudget.Aucune());

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitNePasPublierLaConsommationDUnBudgetSaisiMaisNonApprouve() throws Exception {
        // Arrange
        envoyer(post(BUDGETS), gestion, budget(EXERCICE, "10")).andExpect(status().isCreated());

        // Act
        List<ConsommationBudgetPublieeVue> consommations = consommationsPubliees.consommations(locataire, Set.of(jeu.site),
                LocalDate.of(2026, 12, 15), new PartBudget.SiteEntier());

        // Assert
        assertThat(consommations).isEmpty();
    }

    @Test
    void doitNePasPublierLaConsommationDUnSiteNonDemande() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(BUDGETS), gestion, budget(EXERCICE, "10")));
        envoyer(post(BUDGETS + "/" + id + "/approbation").header(HttpHeaders.IF_MATCH, "\"0\""), approbation)
                .andExpect(status().isNoContent());

        // Act
        List<ConsommationBudgetPublieeVue> consommations = consommationsPubliees.consommations(locataire, Set.of(jeu.autreSite),
                LocalDate.of(2026, 12, 15), new PartBudget.SiteEntier());

        // Assert
        assertThat(consommations).isEmpty();
    }

    /** Commande envoyée, reçue et facturée, charge interne, crédit et charge émis, puis débours de 100 $ sur la facture. */
    private void imputerUnAchatFactureEtDebourse() throws Exception {
        UUID commande = commande();
        evenements.publishEvent(new BonDeCommandeEmis(locataire, commande, Optional.empty()));
        UUID reception = reception(commande);
        evenements.publishEvent(new ReceptionAttestee(locataire, new ReceptionAttestee.Origine(reception, commande, jeu.site),
                new ReceptionAttestee.Attestation(new Acteur("essai"), Instant.now()), List.of()));
        String facture = idCree(envoyer(post(FINANCE + "/factures"), acheteur, """
                {"numero": "F-2026-0201", "dateFacture": "2026-11-30", "commandeNumero": "%s",
                 "lignes": [{"denreeId": "%s", "quantiteFacturee": 3, "prixFacture": 92}]}
                """.formatted(COMMANDE, jeu.poulet)));
        evenements.publishEvent(new BonDeCommandeEmis(locataire, commande, Optional.empty()));
        evenements.publishEvent(new ChargeInterneInscrite(locataire, UUID.randomUUID(), "T-2026-0201",
                new ChargeInterneInscrite.Sites(jeu.site, jeu.autreSite), new BigDecimal("9.00"), Instant.parse("2026-12-01T13:00:00Z")));
        DemandeCreditEmise.Destinataire destinataire = new DemandeCreditEmise.Destinataire(jeu.nord, jeu.site);
        evenements.publishEvent(new DemandeCreditEmise(locataire, UUID.randomUUID(), "CR-2026-0201", destinataire,
                new DemandeCreditEmise.Somme(new BigDecimal("12.00"), "CAD"), Instant.parse("2026-12-01T16:30:00Z")));
        evenements.publishEvent(new DemandeChargeEmise(locataire, UUID.randomUUID(), "CH-2026-0201", destinataire,
                new DemandeCreditEmise.Somme(new BigDecimal("5.00"), "CAD"), Instant.parse("2026-12-02T16:30:00Z")));
        envoyer(post(BUDGETS + "/comptes-a-payer/" + facture + "/debours"), gestion, """
                {"date": "2026-12-02", "montant": 100, "reference": "CHQ-1"}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isString());
    }

    @Test
    void doitBornerLeDeboursAuSoldeEtValiderSaSaisie() throws Exception {
        // Arrange
        commande();
        String facture = idCree(envoyer(post(FINANCE + "/factures"), acheteur, """
                {"numero": "F-2026-0202", "dateFacture": "2026-11-30", "commandeNumero": "%s",
                 "lignes": [{"denreeId": "%s", "quantiteFacturee": 3, "prixFacture": 92}]}
                """.formatted(COMMANDE, jeu.poulet)));

        // Act
        ResultActions excedent = envoyer(post(BUDGETS + "/comptes-a-payer/" + facture + "/debours"), gestion, """
                {"date": "2026-12-02", "montant": 276.01}
                """);

        // Assert
        excedent.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("finance.debours.depasse-le-solde"));
        envoyer(post(BUDGETS + "/comptes-a-payer/" + facture + "/debours"), gestion, "{\"reference\": \"%s\"}".formatted("R".repeat(41)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)));
        envoyer(post(BUDGETS + "/comptes-a-payer/" + UUID.randomUUID() + "/debours"), gestion, """
                {"date": "2026-12-02", "montant": 1}
                """).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("finance.facture.introuvable"));
        envoyer(post(BUDGETS + "/comptes-a-payer/" + facture + "/debours"), ailleurs, """
                {"date": "2026-12-02", "montant": 1}
                """).andExpect(status().isNotFound());
        envoyer(post(BUDGETS + "/comptes-a-payer/" + facture + "/debours"), lecteur, "{}").andExpect(status().isForbidden());
    }

    @Test
    void doitSaisirLePrevisionnelHebdomadaireDUnSiteDeLaPortee() throws Exception {
        // Arrange
        envoyer(put(BUDGETS + "/previsionnel/" + jeu.site + "/2026-W49"), gerant, "{\"montant\": 64000}").andExpect(status().isNoContent());

        // Act
        ResultActions previsionnel = envoyer(get(BUDGETS + "/previsionnel").param("semaine", "2026-W49").param("siteId",
                jeu.site.toString()), gerant);

        // Assert
        previsionnel.andExpect(status().isOk())
                .andExpect(jsonPath("$.du").value("2026-10-26")).andExpect(jsonPath("$.au").value("2026-12-06"))
                .andExpect(jsonPath("$.estModifiable").value(true))
                .andExpect(jsonPath("$.semaines", hasSize(6)))
                .andExpect(jsonPath("$.semaines[5].semaine").value("2026-W49"))
                .andExpect(jsonPath("$.semaines[5].source").value("SAISI"))
                .andExpect(jsonPath("$.semaines[5].previsionnel").value(64000.0))
                .andExpect(jsonPath("$.semaines[0].source").value("CALCULE"))
                .andExpect(jsonPath("$.semaines[0].saisi").value(nullValue()))
                .andExpect(jsonPath("$.semaines[0].facteurs.presences").isNumber());
        envoyer(get(BUDGETS + "/previsionnel").param("semaine", "2026-W49"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.estModifiable").value(false)).andExpect(jsonPath("$.siteId").value(nullValue()));
        envoyer(put(BUDGETS + "/previsionnel/" + jeu.autreSite + "/2026-W49"), gerant, "{\"montant\": 1}").andExpect(status().isNotFound());
        envoyer(put(BUDGETS + "/previsionnel/" + jeu.site + "/2026-W49"), gerant, "{\"montant\": -1}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.previsionnel.montant-invalide"));
        envoyer(put(BUDGETS + "/previsionnel/" + jeu.site + "/2026-49"), gerant, "{\"montant\": 1}").andExpect(status().isBadRequest());
        envoyer(get(BUDGETS + "/references"), gerant).andExpect(jsonPath("$.porteeLimitee").value(true))
                .andExpect(jsonPath("$.sites", hasSize(1)));
    }

    @Test
    void doitRemplacerLesSeuilsSurLaVersionLueEtRefuserParDefaut() throws Exception {
        // Act
        ResultActions remplacement = envoyer(put(BUDGETS + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), gestion, """
                {"seuilAvertissement": 3, "seuilCritique": 8}
                """);

        // Assert
        remplacement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(BUDGETS + "/references"), lecteur).andExpect(jsonPath("$.parametres.seuilAvertissement").value(3.0))
                .andExpect(jsonPath("$.parametres.version").value(1));
        envoyer(put(BUDGETS + "/parametres").header(HttpHeaders.IF_MATCH, "\"1\""), gestion, """
                {"seuilAvertissement": 9, "seuilCritique": 8}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("seuilCritique"));
        envoyer(put(BUDGETS + "/parametres").header(HttpHeaders.IF_MATCH, "\"1\""), lecteur, "{}").andExpect(status().isForbidden());
        envoyer(get(BUDGETS + "/consommation").param("frequence", "PAR_QUART"), lecteur).andExpect(status().isBadRequest());
        envoyer(get(BUDGETS + "/consommation").param("siteId", jeu.site.toString()), ailleurs).andExpect(status().isNotFound());
        envoyer(get(BUDGETS + "/ecritures").param("nature", "AUTRE"), lecteur).andExpect(status().isBadRequest());
        envoyer(get(BUDGETS), Jetons.porteur(jeu.locataire, "finance.lire")).andExpect(status().isForbidden());
    }

    private UUID commande() {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                                                        livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le,
                                                        envoyee_le)
                VALUES (:t, :id, :numero, :site, :f, DATE '2026-11-30', DATE '2026-12-06', DATE '2026-11-30', 'ENVOYEE', 2, 'essai', now(),
                        'essai', now(), now())
                """).param("t", jeu.locataire).param("id", id).param("numero", COMMANDE).param("site", jeu.site).param("f", jeu.nord)
                .update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :c, :d, 'Poitrine de poulet', :kg, :a, 'N-44120', 'Caisse de 18', 18, 50, 0, 0, 3, 3, 88)
                """).param("t", jeu.locataire).param("c", id).param("d", jeu.poulet).param("kg", jeu.kg).param("a", jeu.pouletNord)
                .update();
        return id;
    }

    private UUID reception(UUID commande) {
        UUID reception = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version,
                                                         commencee_par, commencee_le, modifie_par, modifie_le)
                VALUES (:t, :id, :c, 'BL-1', DATE '2026-11-30', 'EN_COURS', 0, 'essai', now(), 'essai', now())
                """).param("t", jeu.locataire).param("id", reception).param("c", commande).update();
        proprietaire().sql("""
                INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree,
                                                                 quantite_retournee, saisi_par, saisi_le)
                VALUES (:t, :r, :d, 1, 3, 0, 'essai', now())
                """).param("t", jeu.locataire).param("r", reception).param("d", jeu.poulet).update();
        proprietaire().sql("""
                UPDATE approvisionnement.reception SET etat = 'ATTESTEE', version = 1, attestee_par = 'essai', attestee_le = now()
                WHERE locataire_id = :t AND id = :id
                """).param("t", jeu.locataire).param("id", reception).update();
        return reception;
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

package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReprendreImputationsCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * File de reprise des imputations de bout en bout sur PostgreSQL réel (VF-41, EF-51 ; ADR 0169) : un fait consigné est rejoué par le
 * passage et ses écritures inscrites une seule fois ; une imputation abandonnée se relance ; état lisible, filtre validé, refus par
 * défaut et isolation des tenants.
 */
class ImputationsEnRepriseControllerTest extends IntegrationPostgres {

    private static final String BUDGETS = "/api/v1/finance/budgets";
    private static final String IMPUTATIONS = BUDGETS + "/imputations";

    @Autowired
    private ImputationsEnEchecRepository file;

    @Autowired
    private ReprendreImputationsGestionnaire reprise;

    private CoutJeuEssai jeu;
    private LocataireId locataire;
    private String parametrage;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
        parametrage = Jetons.porteur(jeu.locataire, "finance.parametrer", "finance.budget.lire");
    }

    private ImputationEnEchec consigner(String reference, Instant le) {
        ImputationEnEchec imputation = ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire,
                new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, UUID.randomUUID(), new FaitBudgetaire.Reference(reference,
                        LocalDate.of(2026, 12, 14), "CAD"), List.of(new FaitBudgetaire.Ligne(jeu.site, NatureEcriture.AJUSTEMENT,
                        new BigDecimal("-12.00")))), new ImputationEnEchec.Echec("PessimisticLockException", le));
        file.consigner(imputation);
        return imputation;
    }

    @Test
    void doitRejouerUnFaitDuEtInscrireSesEcrituresUneSeuleFois() throws Exception {
        // Arrange
        ImputationEnEchec imputation = consigner("CR-2026-0300", Instant.now().minus(Duration.ofMinutes(10)));

        // Act
        reprise.traiter(new ReprendreImputationsCommande(locataire));

        // Assert
        envoyer(get(IMPUTATIONS).param("etat", "REPRISE"), parametrage).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(imputation.id().valeur().toString()))
                .andExpect(jsonPath("$.elements[0].genre").value("ECRITURES"))
                .andExpect(jsonPath("$.elements[0].source").value("DEMANDE"))
                .andExpect(jsonPath("$.elements[0].reference").value("CR-2026-0300"))
                .andExpect(jsonPath("$.elements[0].essais").value(1))
                .andExpect(jsonPath("$.elements[0].dernierCode").value("PessimisticLockException"))
                .andExpect(jsonPath("$.elements[0].repriseLe").isString())
                .andExpect(jsonPath("$.elements[0].prochainEssai").value(nullValue()));
        envoyer(get(BUDGETS + "/ecritures").param("exercice", "2026").param("nature", "AJUSTEMENT"), parametrage)
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        reprise.traiter(new ReprendreImputationsCommande(locataire));
        envoyer(post(IMPUTATIONS + "/" + imputation.id().valeur() + "/relance"), parametrage).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("finance.imputation.non-relancable"));
    }

    @Test
    void doitRelancerUneImputationAbandonneeEtRefuserParDefaut() throws Exception {
        // Arrange
        ImputationEnEchec imputation = consigner("CR-2026-0301", Instant.now().plus(Duration.ofHours(1)));
        IntStream.rangeClosed(2, 6).forEach(essai -> imputation.echouer(new ImputationEnEchec.Echec("QueryTimeoutException", Instant.now())));
        file.enregistrer(imputation);

        // Act
        ResultActions relance = envoyer(post(IMPUTATIONS + "/" + imputation.id().valeur() + "/relance"), parametrage);

        // Assert
        relance.andExpect(status().isNoContent());
        envoyer(get(IMPUTATIONS).param("etat", "EN_ATTENTE"), parametrage).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].essais").value(0))
                .andExpect(jsonPath("$.elements[0].prochainEssai").isString());
        envoyer(get(IMPUTATIONS).param("etat", "OUVERTE"), parametrage).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("finance.imputation.etat-invalide"));
        envoyer(post(IMPUTATIONS + "/" + UUID.randomUUID() + "/relance"), parametrage).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("finance.imputation.introuvable"));
        String lecteur = Jetons.porteur(jeu.locataire, "finance.budget.lire");
        envoyer(get(IMPUTATIONS), lecteur).andExpect(status().isForbidden());
        envoyer(post(IMPUTATIONS + "/" + imputation.id().valeur() + "/relance"), lecteur).andExpect(status().isForbidden());
        String ailleurs = Jetons.porteur(UUID.randomUUID(), "finance.parametrer");
        envoyer(post(IMPUTATIONS + "/" + imputation.id().valeur() + "/relance"), ailleurs).andExpect(status().is4xxClientError());
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }
}

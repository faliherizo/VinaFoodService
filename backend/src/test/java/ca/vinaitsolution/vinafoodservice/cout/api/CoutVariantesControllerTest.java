package ca.vinaitsolution.vinafoodservice.cout.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Coût d'une version et de sa variante, coût du lot et coût d'une page du bottin de bout en bout sur PostgreSQL réel (VF-88, EF-02,
 * EF-05, EF-08) : mêmes règles de prix que le coût des recettes, devise de tenue, portée (fournisseur, site hors portée) et isolement.
 */
class CoutVariantesControllerTest extends IntegrationPostgres {

    private static final String COUTS = "/api/v1/couts/recettes";

    private CoutJeuEssai jeu;
    private String conseillere;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer().gabarit();
        conseillere = Jetons.porteur(jeu.locataire, "cout.lire", "recette.lire");
    }

    @Test
    void doitChiffrerLeGabaritTelQuePrevuEtSonLotDansLaDeviseDeTenue() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&portions=20", conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.cout.recetteId").value(jeu.gabarit.toString()))
                .andExpect(jsonPath("$.cout.version").value(1))
                .andExpect(jsonPath("$.cout.cout").value(7.46))
                .andExpect(jsonPath("$.cout.coutParPortion").value(0.75))
                .andExpect(jsonPath("$.cout.devise").value("CAD"))
                .andExpect(jsonPath("$.cout.lignes[0].offre.fournisseur").value("Distribution Nord"))
                .andExpect(jsonPath("$.lot.portions").value(20))
                .andExpect(jsonPath("$.lot.cout").value(14.92));
    }

    @Test
    void doitExprimerLeCoutDansLaDeviseDeTenueFixeeParLaFinance() throws Exception {
        // Arrange
        jeu.deviseDeTenue("EUR");

        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "", conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cout.devise").value("EUR"));
    }

    @Test
    void doitRecalculerLeCoutDeLaVarianteSansCreerDeRecette() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&portions=20&substitution=1:" + jeu.lait, conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.cout.lignes[0].denreeId").value(jeu.lait.toString()))
                .andExpect(jsonPath("$.cout.lignes[0].quantite").value(2.0))
                .andExpect(jsonPath("$.cout.lignes[0].offre.codeProduit").value("N-20410"))
                .andExpect(jsonPath("$.cout.cout").value(2.68))
                .andExpect(jsonPath("$.cout.coutParPortion").value(0.27))
                .andExpect(jsonPath("$.lot.cout").value(5.35));
    }

    @Test
    void doitLaisserLaRecetteInchangeeApresLeCoutDUneVariante() throws Exception {
        // Act
        ResultActions variante = version(jeu.gabarit, 1, "&portions=20&substitution=1:" + jeu.lait, conseillere);

        // Assert
        variante.andExpect(status().isOk());
        envoyer("/api/v1/recette/recettes/" + jeu.gabarit, Jetons.porteur(jeu.locataire, "recette.lire")).andExpect(status().isOk())
                .andExpect(jsonPath("$.versions", hasSize(1))).andExpect(jsonPath("$.versionActive").value(1));
    }

    @Test
    void doitTaireLaCompositionDUneVersionAQuiNeLitPasLeBottin() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "", Jetons.porteur(jeu.locataire, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.recette.introuvable"));
    }

    @Test
    void doitSignalerLeGabaritAuBottin() throws Exception {
        // Act
        ResultActions reponse = envoyer("/api/v1/recette/recettes?recherche=prot", Jetons.porteur(jeu.locataire, "recette.lire"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].id").value(jeu.gabarit.toString()))
                .andExpect(jsonPath("$.elements[0].estGabarit").value(true));
    }

    @Test
    void doitEcarterUnIdentifiantVideDeLaPage() throws Exception {
        // Act
        ResultActions reponse = selection("&recetteId=&recetteId=" + jeu.gabarit, conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].recetteId").value(jeu.gabarit.toString()));
    }

    @Test
    void doitRefuserUnePageSansAutreIdentifiantQueVide() throws Exception {
        // Act
        ResultActions reponse = selection("&recetteId=", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("cout.recettes.selection-invalide"));
    }

    @Test
    void doitLireUnParametreDeSubstitutionSeulEtVideCommeAucunChoix() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&substitution=", conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cout.lignes[0].denreeId").value(jeu.poulet.toString()))
                .andExpect(jsonPath("$.cout.cout").value(7.46));
    }

    @Test
    void doitRefuserUnChoixVide() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&substitution=&substitution=1:" + jeu.lait, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("cout.substitution.invalide"));
    }

    @Test
    void doitRendreUneVarianteSansPrixAuSitePartielle() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&substitution=1:" + jeu.farine, conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.cout.estPartiel").value(true))
                .andExpect(jsonPath("$.cout.intervalle").value(nullValue()))
                .andExpect(jsonPath("$.cout.lignes[0].cause").value("SANS_PRIX"))
                .andExpect(jsonPath("$.cout.lignes[0].denree").value("Farine tout usage"));
    }

    @Test
    void doitRefuserUneDenreeQuiNEstPasUnSubstitutDeclare() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&substitution=1:" + UUID.randomUUID(), conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("substitution"))
                .andExpect(jsonPath("$.erreurs[0].code").value("recette.substitution.non-prevue"));
    }

    @Test
    void doitRefuserUnRangAbsentDeLaVersion() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&substitution=2:" + jeu.lait, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("recette.substitution.rang-invalide"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"&substitution=pas-un-choix", "&substitution=0:00000000-0000-4000-8000-000000000001",
        "&substitution=1:00000000-0000-4000-8000-000000000001&substitution=1:00000000-0000-4000-8000-000000000002"})
    void doitRefuserUneSubstitutionMalFormee(String parametres) throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, parametres, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("substitution"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.substitution.invalide"));
    }

    @Test
    void doitRefuserPlusDeSoixanteChoix() throws Exception {
        // Arrange
        String choix = "&substitution=1:00000000-0000-4000-8000-000000000001".repeat(61);

        // Act
        ResultActions reponse = version(jeu.gabarit, 1, choix, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("cout.substitution.invalide"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "100001"})
    void doitRefuserDesPortionsHorsBornes(String portions) throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "&portions=" + portions, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("portions"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.portions.invalides"));
    }

    @Test
    void doitExigerLeSiteDuCoutDUneVersion() throws Exception {
        // Act
        ResultActions reponse = envoyer(COUTS + "/" + jeu.gabarit + "/versions/1", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("cout.site.requis"));
    }

    @Test
    void doitRendre404PourUneVersionInconnue() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 9, "", conseillere);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.recette.introuvable"));
    }

    @Test
    void doitRendre404PourLaRecetteDUnAutreTenant() throws Exception {
        // Arrange
        CoutJeuEssai autre = new CoutJeuEssai(proprietaire()).preparer().gabarit();

        // Act
        ResultActions reponse = version(autre.gabarit, 1, "", conseillere);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.recette.introuvable"));
    }

    @Test
    void doitRendre404PourLeCoutDUneVersionAUnSiteHorsDeLaPortee() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "", Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRendre404AUnFournisseurMemeMuniDeLaPermission() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "", Jetons.porteurRattache(jeu.locataire, jeu.nord, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRefuserLeCoutDUneVersionSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = version(jeu.gabarit, 1, "", Jetons.porteur(jeu.locataire, "recette.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitChiffrerLesRecettesDUnePageDuBottinEnUneLecture() throws Exception {
        // Act
        ResultActions reponse = selection("&date=" + CoutJeuEssai.JOUR + "&recetteId=" + jeu.saute + "&recetteId=" + jeu.crepes
                + "&recetteId=" + jeu.gabarit, conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nom").value(contains("Sauté", "Sauté de protéines")))
                .andExpect(jsonPath("$[0].cout").value(7.86))
                .andExpect(jsonPath("$[0].devise").value("CAD"))
                .andExpect(jsonPath("$[1].coutParPortion").value(0.75));
    }

    @Test
    void doitNeRienRendrePourLesRecettesDUnAutreTenant() throws Exception {
        // Arrange
        CoutJeuEssai autre = new CoutJeuEssai(proprietaire()).preparer();

        // Act
        ResultActions reponse = selection("&recetteId=" + autre.saute, conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRefuserUnePageSansRecette() throws Exception {
        // Act
        ResultActions reponse = selection("", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("recetteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.recettes.selection-invalide"));
    }

    @Test
    void doitRefuserUnePagePlusGrandeQueLaPagination() throws Exception {
        // Arrange
        String recettes = IntStream.range(0, 101).mapToObj(rang -> "&recetteId=" + new UUID(0xB0, rang)).collect(Collectors.joining());

        // Act
        ResultActions reponse = selection(recettes, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("cout.recettes.selection-invalide"));
    }

    @Test
    void doitRendre404PourLaPageDUnSiteHorsDeLaPortee() throws Exception {
        // Act
        ResultActions reponse = selection("&recetteId=" + jeu.saute, Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRefuserLaPageAUnFournisseur() throws Exception {
        // Act
        ResultActions reponse = selection("&recetteId=" + jeu.saute, Jetons.porteurRattache(jeu.locataire, jeu.nord, "organisation.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions version(UUID recette, int numero, String parametres, String jeton) throws Exception {
        return envoyer(COUTS + "/" + recette + "/versions/" + numero + "?siteId=" + jeu.site + "&date=" + CoutJeuEssai.JOUR + parametres,
                jeton);
    }

    private ResultActions selection(String parametres, String jeton) throws Exception {
        return envoyer(COUTS + "/selection?siteId=" + jeu.site + parametres, jeton);
    }

    private ResultActions envoyer(String chemin, String jeton) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}

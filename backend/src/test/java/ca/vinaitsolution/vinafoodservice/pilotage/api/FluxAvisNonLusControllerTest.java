package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.api.ScenarioSurveillance;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.io.UnsupportedEncodingException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.support.Recepteurs.attendre;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Flux du compteur de mes avis non lus de bout en bout sur PostgreSQL réel (VF-77, ADR 0194) : nombre envoyé à l'ouverture, poussé à
 * l'émission par le passage des avis et à la lecture dans un autre onglet, à la seule personne de son tenant ; refus sans jeton et
 * au-delà de la limite par personne. Chaque flux ouvert est fermé en fin d'essai.
 */
class FluxAvisNonLusControllerTest extends IntegrationPostgres {

    private static final String AVIS = "/api/v1/pilotage/alertes/avis";
    private static final String FLUX = AVIS + "/non-lus/flux";
    private static final Pattern NOMBRES = Pattern.compile("event:non-lus\\ndata:\\{\"nonLus\":(\\d+)}");

    @Autowired
    private AvisAlertesRepository avis;
    @Autowired
    private Horloge horloge;
    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private EmettreAvisAlertesGestionnaire emission;
    private final UUID tenant = UUID.randomUUID();
    private final String chef = Jetons.porteurSujet(tenant, "chef-vf77");
    private final String gerant = Jetons.porteurSujet(tenant, "gerant-vf77");
    private final List<MvcResult> ouverts = new ArrayList<>();

    @AfterEach
    void fermerLesFlux() {
        ouverts.stream().filter(flux -> flux.getRequest().isAsyncStarted())
                .forEach(flux -> flux.getRequest().getAsyncContext().complete());
    }

    @Test
    void doitEnvoyerMonNombreDAvisNonLusDesLOuverture() throws Exception {
        // Arrange
        emettre(tenant, "chef-vf77", 2);

        // Act
        MvcResult flux = ouvrir(chef);

        // Assert
        assertThat(attendre(() -> nombres(flux).equals(List.of(2L)))).isTrue();
    }

    @Test
    void doitOuvrirUnFluxDEvenementsQueNiLeNavigateurNiNginxNeRetiennent() throws Exception {
        // Act
        ResultActions flux = demander(chef);

        // Assert
        flux.andExpect(status().isOk()).andExpect(request().asyncStarted())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/event-stream"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string("X-Accel-Buffering", "no"));
    }

    @Test
    void doitNeRienEnvoyerQueLeNombre() throws Exception {
        // Arrange
        emettre(tenant, "chef-vf77", 1);

        // Act
        MvcResult flux = ouvrir(chef);

        // Assert
        assertThat(attendre(() -> contenu(flux).equals("event:non-lus\ndata:{\"nonLus\":1}\n\n"))).isTrue();
    }

    @Test
    void doitPousserLaBaisseDansMesAutresOngletsQuandJeMarqueUnAvisLu() throws Exception {
        // Arrange
        UUID lu = emettre(tenant, "chef-vf77", 2).getFirst();
        MvcResult premier = ouvrir(chef);
        MvcResult second = ouvrir(chef);
        attendre(() -> nombres(premier).size() == 1 && nombres(second).size() == 1);

        // Act
        mvc.perform(post(AVIS + "/" + lu + "/lecture").header(HttpHeaders.AUTHORIZATION, chef)).andExpect(status().isNoContent());

        // Assert
        assertThat(attendre(() -> nombres(premier).equals(List.of(2L, 1L)) && nombres(second).equals(List.of(2L, 1L)))).isTrue();
    }

    @Test
    void doitNePousserNiAUneAutrePersonneNiAUnAutreTenant() throws Exception {
        // Arrange
        UUID lu = emettre(tenant, "chef-vf77", 1).getFirst();
        UUID ailleurs = UUID.randomUUID();
        emettre(ailleurs, "chef-vf77", 1);
        MvcResult duGerant = ouvrir(gerant);
        MvcResult duChefAilleurs = ouvrir(Jetons.porteurSujet(ailleurs, "chef-vf77"));
        MvcResult temoin = ouvrir(chef);
        attendre(() -> nombres(temoin).size() == 1 && nombres(duGerant).size() == 1 && nombres(duChefAilleurs).size() == 1);

        // Act
        mvc.perform(post(AVIS + "/" + lu + "/lecture").header(HttpHeaders.AUTHORIZATION, chef)).andExpect(status().isNoContent());

        // Assert
        assertThat(attendre(() -> nombres(temoin).equals(List.of(1L, 0L)))).isTrue();
        Recepteurs.patienter();
        assertThat(nombres(duGerant)).containsExactly(0L);
        assertThat(nombres(duChefAilleurs)).containsExactly(1L);
    }

    @Test
    void doitPousserLeNombreQuandLePassageDesAvisMEnEmetUn() throws Exception {
        // Arrange
        Instant le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        ScenarioSurveillance scenario = new ScenarioSurveillance(mvc, entrees).monter(le);
        String lecteur = Jetons.porteur(scenario.locataire(), "inventaire.lire", "production.lire", "pilotage.lire");
        scenario.lot("3", horloge.aujourdhui().minusDays(1), le);
        scenario.envoyer(put(AVIS.replace("/avis", "/abonnements/moi")), lecteur, "{\"cibles\": [{\"type\": \"DATE_LIMITE\"}]}")
                .andExpect(status().isNoContent());
        MvcResult flux = ouvrir(lecteur);
        attendre(() -> nombres(flux).equals(List.of(0L)));

        // Act
        emission.traiter(new EmettreAvisAlertesCommande(new LocataireId(scenario.locataire())));

        // Assert
        assertThat(attendre(() -> nombres(flux).equals(List.of(0L, 1L)))).isTrue();
    }

    @Test
    void doitRefuserLeFluxSansJeton() throws Exception {
        // Act
        ResultActions anonyme = mvc.perform(get(FLUX));

        // Assert
        anonyme.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserUnSixiemeFluxDeLaMemePersonne() throws Exception {
        // Arrange
        ouvrir(chef);
        ouvrir(chef);
        ouvrir(chef);
        ouvrir(chef);
        ouvrir(chef);

        // Act
        ResultActions sixieme = mvc.perform(get(FLUX).header(HttpHeaders.AUTHORIZATION, chef));

        // Assert
        sixieme.andExpect(status().isTooManyRequests()).andExpect(header().string(HttpHeaders.RETRY_AFTER, "60"))
                .andExpect(jsonPath("$.code").value("pilotage.avis.flux-sature"));
    }

    private MvcResult ouvrir(String jeton) throws Exception {
        return demander(jeton).andExpect(request().asyncStarted()).andReturn();
    }

    /** Demande le flux et le retient, pour le fermer en fin d'essai. */
    private ResultActions demander(String jeton) throws Exception {
        ResultActions demande = mvc.perform(get(FLUX).header(HttpHeaders.AUTHORIZATION, jeton));
        ouverts.add(demande.andReturn());
        return demande;
    }

    private List<UUID> emettre(UUID locataire, String destinataire, int nombre) {
        List<AvisAlerte> emis = IntStream.range(0, nombre).mapToObj(rang -> new AvisAlerte(UUID.randomUUID(), destinataire,
                new AvisAlerte.Objet("vf77-" + UUID.randomUUID(), TypeAlerte.SURPLUS, UUID.randomUUID()), horloge.maintenant(),
                Optional.empty())).toList();
        return avis.emettre(new LocataireId(locataire), emis).stream().map(AvisAlerte::id).toList();
    }

    private static String contenu(MvcResult flux) {
        try {
            MockHttpServletResponse reponse = flux.getResponse();
            return reponse.getContentAsString();
        } catch (UnsupportedEncodingException illisible) {
            throw new IllegalStateException(illisible);
        }
    }

    private static List<Long> nombres(MvcResult flux) {
        Matcher trouve = NOMBRES.matcher(contenu(flux));
        return trouve.results().map(resultat -> Long.parseLong(resultat.group(1))).toList();
    }
}

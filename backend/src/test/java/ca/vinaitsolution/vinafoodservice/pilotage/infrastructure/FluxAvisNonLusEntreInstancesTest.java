package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.dialecte.postgresql.adaptateur.DiffusionEntreInstancesPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.MarquerAvisLuCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.MarquerAvisLuGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.RecepteurFluxMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.support.Recepteurs.attendre;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Deux instances de l'API sur la même base (VF-77, ADR 0194) : l'application de l'essai lit un avis (première instance) ; une seconde
 * instance, avec sa propre connexion d'écoute, tient le flux de la personne et reçoit le nouveau nombre, recompté sous la portée du
 * tenant. Les flux d'une autre personne ou d'un autre tenant, tenus par la seconde instance, ne reçoivent rien.
 */
class FluxAvisNonLusEntreInstancesTest extends IntegrationPostgres {

    private static final Instant FIN = Instant.parse("2099-01-01T00:00:00Z");

    @Autowired
    private AvisAlertesRepository repository;
    @Autowired
    private AvisAlertesLecture lecture;
    @Autowired
    private RegistreLocataires registre;
    @Autowired
    private Horloge horloge;
    @Autowired
    private MarquerAvisLuGestionnaire marquer;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private DataSource source;
    private DiffusionEntreInstancesPostgresqlAdaptateur diffusion;
    private FluxAvisNonLusAdaptateur seconde;
    private final LocataireId tenant = new LocataireId(UUID.randomUUID());

    @BeforeEach
    void demarrerLaSecondeInstance() {
        Jetons.inscrire(tenant.valeur());
        diffusion = new DiffusionEntreInstancesPostgresqlAdaptateur(jdbc, source, horloge,
                new DiffusionEntreInstancesPostgresqlAdaptateur.Reglages(Duration.ofMillis(50), Duration.ofMillis(200), Duration.ofSeconds(30)));
        seconde = new FluxAvisNonLusAdaptateur(new FluxAvisNonLusAdaptateur.Sources(lecture, registre, horloge), diffusion,
                new FluxAvisNonLusAdaptateur.Limites(5, 10));
        Recepteurs.Memoire prete = new Recepteurs.Memoire();
        seconde.ecouter();
        diffusion.ecouter(FluxAvisNonLusAdaptateur.CANAL, prete);
        attendre(() -> prete.reprises.get() == 1);
    }

    @AfterEach
    void arreterLaSecondeInstance() {
        diffusion.close();
    }

    @Test
    void doitPousserAuFluxTenuParUneAutreInstanceLaLectureFaiteSurLaPremiere() {
        // Arrange
        UUID lu = emettre(tenant, "chef", 2).getFirst();
        RecepteurFluxMemoire recepteur = ouvrir(tenant, "chef");

        // Act
        marquer.traiter(new MarquerAvisLuCommande(tenant, new Acteur("chef"), new AvisAlerteId(lu)));

        // Assert
        assertThat(attendre(() -> recepteur.nombres.equals(List.of(2L, 1L)))).isTrue();
    }

    @Test
    void doitNePousserNiAUneAutrePersonneNiAUnAutreTenantSurLAutreInstance() {
        // Arrange
        UUID lu = emettre(tenant, "chef", 1).getFirst();
        LocataireId ailleurs = new LocataireId(UUID.randomUUID());
        emettre(ailleurs, "chef", 1);
        RecepteurFluxMemoire gerant = ouvrir(tenant, "gerant");
        RecepteurFluxMemoire chefAilleurs = ouvrir(ailleurs, "chef");
        RecepteurFluxMemoire temoin = ouvrir(tenant, "chef");

        // Act
        marquer.traiter(new MarquerAvisLuCommande(tenant, new Acteur("chef"), new AvisAlerteId(lu)));

        // Assert
        assertThat(attendre(() -> temoin.nombres.equals(List.of(1L, 0L)))).isTrue();
        Recepteurs.patienter();
        assertThat(gerant.nombres).containsExactly(0L);
        assertThat(chefAilleurs.nombres).containsExactly(1L);
    }

    private RecepteurFluxMemoire ouvrir(LocataireId locataire, String destinataire) {
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();
        seconde.ouvrir(locataire, destinataire, FIN, recepteur).orElseThrow();
        return recepteur;
    }

    private List<UUID> emettre(LocataireId locataire, String destinataire, int nombre) {
        List<AvisAlerte> emis = IntStream.range(0, nombre).mapToObj(rang -> new AvisAlerte(UUID.randomUUID(), destinataire,
                new AvisAlerte.Objet("vf77-" + UUID.randomUUID(), TypeAlerte.SURPLUS, UUID.randomUUID()), horloge.maintenant(),
                Optional.empty())).toList();
        return repository.emettre(locataire, emis).stream().map(AvisAlerte::id).toList();
    }
}

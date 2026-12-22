package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du flux du compteur des avis non lus (VF-77, ADR 0194) : nombre envoyé dès l'ouverture, compté pour la seule personne dans
 * son tenant ; limites par personne et par instance ; place libérée à la fermeture.
 */
public interface FluxAvisNonLusContrat {

    LocataireId TENANT = new LocataireId(UUID.fromString("0f770000-0000-4000-8000-000000000077"));
    Instant FIN = Instant.parse("2026-12-22T15:15:00Z");

    /** Flux à ces limites ; aucun avis émis. */
    FluxAvisNonLus flux(int parPersonne, int parInstance);

    /** Émet autant d'avis non lus à ce destinataire, sur le support des avis du flux. */
    void emettre(LocataireId locataire, String destinataire, int nombre);

    @Test
    default void doitEnvoyerMonNombreDAvisNonLusDesLOuverture() {
        // Arrange
        FluxAvisNonLus flux = flux(5, 10);
        emettre(TENANT, "chef", 2);
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();

        // Act
        flux.ouvrir(TENANT, "chef", FIN, recepteur);

        // Assert
        assertThat(recepteur.nombres).containsExactly(2L);
    }

    @Test
    default void doitNeCompterQueLesAvisDeLaPersonneDansSonTenant() {
        // Arrange
        FluxAvisNonLus flux = flux(5, 10);
        emettre(TENANT, "chef", 2);
        emettre(TENANT, "gerant", 3);
        emettre(new LocataireId(UUID.randomUUID()), "chef", 4);
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();

        // Act
        flux.ouvrir(TENANT, "chef", FIN, recepteur);

        // Assert
        assertThat(recepteur.nombres).containsExactly(2L);
    }

    @Test
    default void doitRendreLaFinDemandee() {
        // Arrange
        FluxAvisNonLus flux = flux(5, 10);

        // Act
        Optional<FluxAvisNonLus.Abonnement> abonnement = flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());

        // Assert
        assertThat(abonnement).map(FluxAvisNonLus.Abonnement::fin).contains(FIN);
    }

    @Test
    default void doitRefuserUnFluxDeTropPourLaPersonne() {
        // Arrange
        FluxAvisNonLus flux = flux(2, 10);
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());
        RecepteurFluxMemoire refuse = new RecepteurFluxMemoire();

        // Act
        Optional<FluxAvisNonLus.Abonnement> troisieme = flux.ouvrir(TENANT, "chef", FIN, refuse);

        // Assert
        assertThat(troisieme).isEmpty();
        assertThat(refuse.nombres).isEmpty();
    }

    @Test
    default void doitAccepterUneAutrePersonneQuandLaPremiereEstAuMaximum() {
        // Arrange
        FluxAvisNonLus flux = flux(1, 10);
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());

        // Act
        Optional<FluxAvisNonLus.Abonnement> autre = flux.ouvrir(TENANT, "gerant", FIN, new RecepteurFluxMemoire());

        // Assert
        assertThat(autre).isPresent();
    }

    @Test
    default void doitAccepterLaMemePersonneDansUnAutreTenantQuandLaPremiereEstAuMaximum() {
        // Arrange
        FluxAvisNonLus flux = flux(1, 10);
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());

        // Act
        Optional<FluxAvisNonLus.Abonnement> ailleurs = flux.ouvrir(new LocataireId(UUID.randomUUID()), "chef", FIN,
                new RecepteurFluxMemoire());

        // Assert
        assertThat(ailleurs).isPresent();
    }

    @Test
    default void doitRefuserUnFluxDeTropPourLInstance() {
        // Arrange
        FluxAvisNonLus flux = flux(5, 2);
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());
        flux.ouvrir(TENANT, "gerant", FIN, new RecepteurFluxMemoire());

        // Act
        Optional<FluxAvisNonLus.Abonnement> troisieme = flux.ouvrir(TENANT, "cuisinier", FIN, new RecepteurFluxMemoire());

        // Assert
        assertThat(troisieme).isEmpty();
    }

    @Test
    default void doitLibererSaPlaceALaFermeture() {
        // Arrange
        FluxAvisNonLus flux = flux(1, 10);
        flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire()).orElseThrow().fermer();

        // Act
        Optional<FluxAvisNonLus.Abonnement> rouvert = flux.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire());

        // Assert
        assertThat(rouvert).isPresent();
    }
}

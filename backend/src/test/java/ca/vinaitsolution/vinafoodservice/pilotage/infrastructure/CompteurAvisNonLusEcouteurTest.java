package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstancesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AvisAlertesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlerteLu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.evenement.CompteurAvisNonLusEcouteur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ca.vinaitsolution.vinafoodservice.support.TransactionsMemoire;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Signal du compteur après la validation d'une émission ou d'une lecture (VF-77, ADR 0194) : un signal par destinataire, dans une
 * transaction propre ; le sujet n'y passe qu'en empreinte ; un signal invalide est écarté seul ; un échec est journalisé sans sujet et
 * n'interrompt pas l'appelant.
 */
class CompteurAvisNonLusEcouteurTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());

    private final DiffusionEntreInstancesMemoire diffusion = new DiffusionEntreInstancesMemoire();
    private final TransactionsMemoire transactions = new TransactionsMemoire();
    private final CompteurAvisNonLusEcouteur ecouteur = new CompteurAvisNonLusEcouteur(flux(diffusion), transactions);

    @Test
    void doitSignalerChaqueDestinataireDUneEmission() {
        // Act
        ecouteur.emis(new AvisAlertesEmis(TENANT, Set.of("chef", "gerant")));

        // Assert
        assertThat(diffusion.publies).containsExactlyInAnyOrder(signal("chef"), signal("gerant"));
    }

    @Test
    void doitSignalerLeLecteurDUnAvisLu() {
        // Act
        ecouteur.lu(new AvisAlerteLu(TENANT, "chef"));

        // Assert
        assertThat(diffusion.publies).containsExactly(signal("chef"));
    }

    @Test
    void doitSignalerDansUneTransactionPropreValidee() {
        // Act
        ecouteur.lu(new AvisAlerteLu(TENANT, "chef"));

        // Assert
        assertThat(transactions.validees).isEqualTo(1);
    }

    @Test
    void doitEcarterLeSeulSignalInvalideEtSignalerLesAutresDestinataires() {
        // Arrange
        DiffusionEntreInstancesMemoire acceptes = new DiffusionEntreInstancesMemoire();
        CompteurAvisNonLusEcouteur refusantChef = new CompteurAvisNonLusEcouteur(flux(new RefusDuChef(acceptes)), transactions);
        JournalCapture capture = JournalCapture.de(CompteurAvisNonLusEcouteur.class);

        // Act
        refusantChef.emis(new AvisAlertesEmis(TENANT, Set.of("chef", "gerant")));

        // Assert
        capture.close();
        assertThat(acceptes.publies).containsExactly(signal("gerant"));
        assertThat(transactions.validees).isEqualTo(1);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.getFormattedMessage())
                .contains(TENANT.valeur().toString(), "IllegalArgumentException").doesNotContain("chef"));
    }

    @Test
    void doitJournaliserLEchecDuLotSansLeSujetNiInterrompreLAppelant() {
        // Arrange
        CompteurAvisNonLusEcouteur enPanne = new CompteurAvisNonLusEcouteur(flux(new DiffusionEnPanne()), transactions);
        JournalCapture capture = JournalCapture.de(CompteurAvisNonLusEcouteur.class);

        // Act
        enPanne.lu(new AvisAlerteLu(TENANT, "chef"));

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.getFormattedMessage())
                .contains(TENANT.valeur().toString(), "IllegalStateException").doesNotContain("chef"));
    }

    private static String signal(String destinataire) {
        return TENANT.valeur() + " " + FluxAvisNonLusAdaptateur.empreinte(TENANT, destinataire);
    }

    /** Diffusion qui refuse, avant la base, le signal du chef, et transmet les autres. */
    private record RefusDuChef(DiffusionEntreInstances suite) implements DiffusionEntreInstances {

        @Override
        public void publier(String canal, String message) {
            if (message.equals(signal("chef"))) {
                throw new IllegalArgumentException("message refusé");
            }
            suite.publier(canal, message);
        }

        @Override
        public Ecoute ecouter(String canal, Recepteur recepteur) {
            return suite.ecouter(canal, recepteur);
        }
    }

    /** Diffusion dont la base est injoignable. */
    private static final class DiffusionEnPanne implements DiffusionEntreInstances {

        @Override
        public void publier(String canal, String message) {
            throw new IllegalStateException("base injoignable");
        }

        @Override
        public Ecoute ecouter(String canal, Recepteur recepteur) {
            return () -> { };
        }
    }

    private static FluxAvisNonLusAdaptateur flux(DiffusionEntreInstances diffusion) {
        RegistreLocataires registre = new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                return true;
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return false;
            }
        };
        return new FluxAvisNonLusAdaptateur(new FluxAvisNonLusAdaptateur.Sources(new AvisAlertesMemoire(), registre,
                new HorlogeReglable(Instant.parse("2026-12-22T15:00:00Z"))), diffusion, new FluxAvisNonLusAdaptateur.Limites(5, 10));
    }
}

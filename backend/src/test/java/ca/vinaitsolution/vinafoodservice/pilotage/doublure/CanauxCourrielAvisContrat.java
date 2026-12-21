package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des canaux courriel des avis (VF-59, ADR 0186), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface CanauxCourrielAvisContrat {

    Instant LE = Instant.parse("2026-12-20T15:00:00Z");

    CanauxCourrielAvisRepository canaux();

    LocataireId locataire();

    LocataireId autreLocataire();

    @Test
    default void doitRelireUnCanalConsentiAvecSesEnvois() {
        // Arrange
        CanalCourrielAvis canal = CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), locataire(), "chef");
        canal.consentir(LE, LangueAvis.EN_CA);
        canal.reserverEnvoi(LE.plusSeconds(60), PlafondCourrielsAvis.parDefaut());

        // Act
        canaux().enregistrer(canal);

        // Assert
        assertThat(canaux().charger(locataire(), "chef")).hasValueSatisfying(relu -> {
            assertThat(relu.id()).isEqualTo(canal.id());
            assertThat(relu.etat()).isEqualTo(canal.etat());
        });
        assertThat(canaux().charger(locataire(), "gerant")).isEmpty();
    }

    @Test
    default void doitRelireUnRetraitSansConsentement() {
        // Arrange
        CanalCourrielAvis canal = CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), locataire(), "chef");
        canal.consentir(LE, LangueAvis.FR_CA);
        canaux().enregistrer(canal);
        canal.retirer(LE.plusSeconds(60));

        // Act
        canaux().enregistrer(canal);

        // Assert
        assertThat(canaux().charger(locataire(), "chef")).hasValueSatisfying(relu -> {
            assertThat(relu.estConsenti()).isFalse();
            assertThat(relu.etat().retireLe()).contains(LE.plusSeconds(60));
        });
    }

    @Test
    default void doitNeRendrePourEnvoiQueLesCanauxConsentisDesDestinatairesDemandes() {
        // Arrange
        canaux().enregistrer(consenti(locataire(), "chef"));
        canaux().enregistrer(consenti(locataire(), "gerant"));
        canaux().enregistrer(CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), locataire(), "cuisinier"));
        canaux().enregistrer(consenti(autreLocataire(), "chef"));

        // Act
        List<CanalCourrielAvis> consentis = canaux().consentisPourEnvoi(locataire(), Set.of("chef", "cuisinier", "inconnu"));

        // Assert
        assertThat(consentis).extracting(CanalCourrielAvis::destinataire).containsExactly("chef");
        assertThat(canaux().consentisPourEnvoi(locataire(), Set.of())).isEmpty();
    }

    @Test
    default void doitRefuserUnPassageTropVaste() {
        // Arrange
        Set<String> destinataires = IntStream.rangeClosed(0, CanauxCourrielAvisRepository.DESTINATAIRES_MAX).mapToObj(Integer::toString)
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> canaux().consentisPourEnvoi(locataire(), destinataires)).isInstanceOf(RuntimeException.class)
                .hasMessageContaining("au plus " + CanauxCourrielAvisRepository.DESTINATAIRES_MAX);
    }

    @Test
    default void doitRendreLePlafondParDefautPuisCeluiDuTenant() {
        // Arrange
        PlafondCourrielsAvis avant = canaux().plafond(locataire());
        canaux().fixerPlafond(locataire(), new PlafondCourrielsAvis(2), new Acteur("admin"), LE);

        // Act
        canaux().fixerPlafond(locataire(), new PlafondCourrielsAvis(3), new Acteur("admin"), LE.plusSeconds(60));

        // Assert
        assertThat(avant).isEqualTo(PlafondCourrielsAvis.parDefaut());
        assertThat(canaux().plafond(locataire())).isEqualTo(new PlafondCourrielsAvis(3));
        assertThat(canaux().plafond(autreLocataire())).isEqualTo(PlafondCourrielsAvis.parDefaut());
    }

    private static CanalCourrielAvis consenti(LocataireId locataire, String destinataire) {
        CanalCourrielAvis canal = new CanalCourrielAvis(UUID.randomUUID(), locataire, destinataire, new CanalCourrielAvis.Etat(Optional.empty(),
                Optional.empty(), CanalCourrielAvis.Envois.AUCUN));
        canal.consentir(LE, LangueAvis.FR_CA);
        return canal;
    }
}

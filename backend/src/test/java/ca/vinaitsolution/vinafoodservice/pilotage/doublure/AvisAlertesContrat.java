package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LectureAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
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

/** Contrat des avis d'alertes (VF-50, ADR 0178), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface AvisAlertesContrat {

    Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    AvisAlertesRepository ecriture();

    AvisAlertesLecture lecture();

    LocataireId locataire();

    LocataireId autreLocataire();

    @Test
    default void doitNEmettreQuUnAvisParAlerteEtParDestinataire() {
        // Arrange
        UUID site = UUID.randomUUID();
        ecriture().emettre(locataire(), List.of(avis("A", "chef", site, LE)));

        // Act
        List<AvisAlerte> ajoutes = ecriture().emettre(locataire(), List.of(avis("A", "chef", site, LE.plusSeconds(60)),
                avis("A", "gerant", site, LE), avis("B", "chef", site, LE.plusSeconds(120))));

        // Assert
        assertThat(ajoutes).extracting(avis -> avis.destinataire() + "/" + avis.objet().cle()).containsExactly("gerant/A", "chef/B");
        assertThat(lecture().avisees(locataire(), "chef", Set.of("A", "B", "C"))).containsExactlyInAnyOrder("A", "B");
        assertThat(lecture().avisees(locataire(), "chef", Set.of())).isEmpty();
    }

    @Test
    default void doitRendreMesAvisDuPlusRecentAuPlusAncienEtCompterLesNonLus() {
        // Arrange
        UUID site = UUID.randomUUID();
        AvisAlerte ancien = avis("A", "chef", site, LE);
        AvisAlerte recent = avis("B", "chef", site, LE.plusSeconds(60));
        ecriture().emettre(locataire(), List.of(ancien, recent, avis("C", "gerant", site, LE)));
        ecriture().marquerLu(locataire(), new AvisAlerteId(ancien.id()), "chef", LE.plusSeconds(120));

        // Act
        Page<AvisAlerte> page = lecture().avis(locataire(), "chef", new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(avis -> {
            assertThat(avis.id()).isEqualTo(recent.id());
            assertThat(avis.objet()).isEqualTo(new AvisAlerte.Objet("B", TypeAlerte.SURPLUS, site));
            assertThat(avis.estLu()).isFalse();
        });
        assertThat(lecture().avis(locataire(), "chef", new Pagination(2, 1)).elements()).singleElement()
                .satisfies(avis -> assertThat(avis.luLe()).contains(LE.plusSeconds(120)));
        assertThat(lecture().nonLus(locataire(), "chef")).isEqualTo(1);
    }

    @Test
    default void doitGarderLaPremiereLecture() {
        // Arrange
        AvisAlerte avis = emis();
        ecriture().marquerLu(locataire(), new AvisAlerteId(avis.id()), "chef", LE.plusSeconds(60));

        // Act
        LectureAvis relu = ecriture().marquerLu(locataire(), new AvisAlerteId(avis.id()), "chef", LE.plusSeconds(120));

        // Assert
        assertThat(relu).isEqualTo(LectureAvis.DEJA_LU);
        assertThat(lecture().avis(locataire(), "chef", new Pagination(1, 20)).elements().getFirst().luLe())
                .contains(LE.plusSeconds(60));
    }

    @Test
    default void doitRefuserDeMarquerLAvisDAutrui() {
        // Arrange
        AvisAlerte avis = emis();

        // Act
        LectureAvis dAutrui = ecriture().marquerLu(locataire(), new AvisAlerteId(avis.id()), "gerant", LE);

        // Assert
        assertThat(dAutrui).isEqualTo(LectureAvis.INTROUVABLE);
        assertThat(lecture().nonLus(locataire(), "chef")).isEqualTo(1);
    }

    @Test
    default void doitRefuserDeMarquerUnAvisInconnu() {
        // Arrange
        emis();

        // Act
        LectureAvis inconnu = ecriture().marquerLu(locataire(), new AvisAlerteId(UUID.randomUUID()), "chef", LE);

        // Assert
        assertThat(inconnu).isEqualTo(LectureAvis.INTROUVABLE);
    }

    @Test
    default void doitRefuserDeMarquerLAvisDUnAutreTenant() {
        // Arrange
        AvisAlerte avis = emis();

        // Act
        LectureAvis autreTenant = ecriture().marquerLu(autreLocataire(), new AvisAlerteId(avis.id()), "chef", LE);

        // Assert
        assertThat(autreTenant).isEqualTo(LectureAvis.INTROUVABLE);
        assertThat(lecture().nonLus(locataire(), "chef")).isEqualTo(1);
    }

    private AvisAlerte emis() {
        AvisAlerte avis = avis("A", "chef", UUID.randomUUID(), LE);
        ecriture().emettre(locataire(), List.of(avis));
        return avis;
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        ecriture().emettre(autreLocataire(), List.of(avis("A", "chef", UUID.randomUUID(), LE)));

        // Act
        Page<AvisAlerte> page = lecture().avis(locataire(), "chef", new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isZero();
        assertThat(lecture().nonLus(locataire(), "chef")).isZero();
        assertThat(lecture().avisees(locataire(), "chef", Set.of("A"))).isEmpty();
    }

    @Test
    default void doitRefuserUneRechercheTropVaste() {
        // Arrange
        Set<String> cles = IntStream.rangeClosed(0, AvisAlertesLecture.CLES_MAX).mapToObj(Integer::toString).collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> lecture().avisees(locataire(), "chef", cles)).isInstanceOf(RuntimeException.class)
                .hasMessageContaining("au plus " + AvisAlertesLecture.CLES_MAX);
    }

    private static AvisAlerte avis(String cle, String destinataire, UUID site, Instant le) {
        return new AvisAlerte(UUID.randomUUID(), destinataire, new AvisAlerte.Objet(cle, TypeAlerte.SURPLUS, site), le, Optional.empty());
    }
}

package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.ConvivesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Convives d'un site (VF-51, ADR 0179) : présences réelles saisies, prévues par les cédules à défaut. */
class ConvivesSiteTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 11, 2);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = new SiteId(UUID.randomUUID());
    private final ContingentId foreurs = new ContingentId(UUID.randomUUID());
    private final ContingentId inconnu = new ContingentId(UUID.randomUUID());

    @Test
    void doitCompterLesJoursSaisisEtPrevoirLesAutresSelonLaRotation() {
        // Arrange
        // 2 jours présents, 1 absent, à partir du lundi : présents lundi, mardi, jeudi ; absents mercredi
        ConvivesSite convives = new ConvivesSite(List.of(cedule(foreurs, new Rotation(2, 1)), cedule(inconnu, new Rotation(5, 0))),
                Map.of(foreurs, 10), 3);

        // Act
        ConvivesSite.Decompte decompte = convives.decompter(LUNDI, LUNDI.plusDays(3), Map.of(LUNDI, 25));

        // Assert
        assertThat(decompte).isEqualTo(new ConvivesSite.Decompte(25, 60, 3));
    }

    @Test
    void doitRefuserUnNombreDeRepasNegatif() {
        // Act & Assert
        assertThatThrownBy(() -> new ConvivesSite(List.of(), Map.of(), -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitCompterUnJourPrevuSansConviveNiRepas() {
        // Arrange
        ConvivesSite convives = new ConvivesSite(List.of(), Map.of(), 0);

        // Act
        ConvivesSite.Decompte decompte = convives.decompter(LUNDI, LUNDI, Map.of());

        // Assert
        assertThat(decompte).isEqualTo(new ConvivesSite.Decompte(0, 0, 1));
    }

    private Cedule cedule(ContingentId contingent, Rotation rotation) {
        return new Cedule(new CeduleId(UUID.randomUUID()), locataire, new Cedule.Affectation(contingent, site), rotation, LUNDI);
    }
}

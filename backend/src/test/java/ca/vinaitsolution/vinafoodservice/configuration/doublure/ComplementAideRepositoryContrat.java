package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des compléments d'aide (MT-11), exécuté contre la doublure et contre Spring Data JPA / PostgreSQL (LSP). */
public interface ComplementAideRepositoryContrat {

    ComplementAideRepository complements();

    private static ComplementAide complement(LocataireId locataire, String cle, String texte) {
        return new ComplementAide(locataire, new CleEcran(cle), Map.of("fr-CA", List.of(new BlocAide.Paragraphe(texte),
                new BlocAide.Lien("Guide", "/aide")), "en-CA", List.of(new BlocAide.Paragraphe("Call extension 1234."))));
    }

    @Test
    default void doitRelireUnComplementDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ComplementAide complement = complement(locataire, "cas", "Joindre le poste 1234.");

        // Act
        complements().enregistrer(complement);

        // Assert
        assertThat(complements().charger(locataire, new CleEcran("cas"))).contains(complement);
        assertThat(complements().charger(new LocataireId(UUID.randomUUID()), new CleEcran("cas"))).isEmpty();
    }

    @Test
    default void doitRemplacerPuisRetirerUnComplement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        complements().enregistrer(complement(locataire, "cas", "Ancienne consigne."));
        complements().enregistrer(complement(locataire, "cas", "Nouvelle consigne."));

        // Act
        boolean retire = complements().retirer(locataire, new CleEcran("cas"));

        // Assert
        assertThat(retire).isTrue();
        assertThat(complements().charger(locataire, new CleEcran("cas"))).isEmpty();
        assertThat(complements().retirer(locataire, new CleEcran("cas"))).isFalse();
    }

    @Test
    default void doitListerLesComplementsParCle() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        complements().enregistrer(complement(locataire, "sejours", "Séjours."));
        complements().enregistrer(complement(locataire, "cas", "Cas."));
        complements().enregistrer(complement(new LocataireId(UUID.randomUUID()), "alertes", "Autre tenant."));

        // Act
        List<ComplementAide> liste = complements().lister(locataire);

        // Assert
        assertThat(liste).extracting(complement -> complement.cle().valeur()).containsExactly("cas", "sejours");
    }

    @Test
    default void neDoitRienRetirerDansUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ComplementAide complement = complement(locataire, "cas", "Joindre le poste 1234.");
        complements().enregistrer(complement);

        // Act
        boolean retire = complements().retirer(new LocataireId(UUID.randomUUID()), new CleEcran("cas"));

        // Assert
        assertThat(retire).isFalse();
        assertThat(complements().charger(locataire, new CleEcran("cas"))).contains(complement);
    }

    @Test
    default void doitCompterLesComplementsDuSeulTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        complements().enregistrer(complement(locataire, "cas", "Cas."));
        complements().enregistrer(complement(locataire, "sejours", "Séjours."));
        complements().enregistrer(complement(new LocataireId(UUID.randomUUID()), "cas", "Autre tenant."));

        // Act
        int nombre = complements().nombre(locataire);

        // Assert
        assertThat(nombre).isEqualTo(2);
    }
}

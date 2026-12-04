package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des appartenances aux organisations partenaires, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface AppartenanceOrganisationContrat {

    AppartenanceOrganisationRepository repository();

    AppartenanceOrganisationLecture lecture();

    /** Un utilisateur inscrit dans le tenant, sous ce sujet. */
    Utilisateur compte(LocataireId locataire, String sujet);

    @Test
    default void doitLireLOrganisationParUtilisateurEtParSujet() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        UUID boreale = UUID.randomUUID();

        // Act
        repository().enregistrer(appartenance(cheffe, boreale));

        // Assert
        assertThat(lecture().organisationDe(cheffe.locataire(), cheffe.id())).contains(new OrganisationPartenaireId(boreale));
        assertThat(lecture().organisationDuSujet(cheffe.locataire(), "cheffe")).contains(new OrganisationPartenaireId(boreale));
    }

    @Test
    default void doitRemplacerLOrganisationDUnUtilisateur() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        UUID nouvelle = UUID.randomUUID();
        repository().enregistrer(appartenance(cheffe, UUID.randomUUID()));

        // Act
        repository().enregistrer(appartenance(cheffe, nouvelle));

        // Assert
        assertThat(lecture().organisationDe(cheffe.locataire(), cheffe.id())).contains(new OrganisationPartenaireId(nouvelle));
    }

    @Test
    default void doitRetirerLAppartenance() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        repository().enregistrer(appartenance(cheffe, UUID.randomUUID()));

        // Act
        repository().retirer(cheffe.locataire(), cheffe.id());

        // Assert
        assertThat(lecture().organisationDe(cheffe.locataire(), cheffe.id())).isEmpty();
        assertThat(lecture().organisationDuSujet(cheffe.locataire(), "cheffe")).isEmpty();
    }

    @Test
    default void doitTolererLeRetraitDUnUtilisateurSansAppartenance() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");

        // Act
        repository().retirer(cheffe.locataire(), cheffe.id());

        // Assert
        assertThat(lecture().organisationDe(cheffe.locataire(), cheffe.id())).isEmpty();
    }

    @Test
    default void doitTaireLAppartenanceDUnAutreTenantEtUnSujetInconnu() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        repository().enregistrer(appartenance(cheffe, UUID.randomUUID()));
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        Optional<OrganisationPartenaireId> chezLeVoisin = lecture().organisationDe(voisin, cheffe.id());

        // Assert
        assertThat(chezLeVoisin).isEmpty();
        assertThat(lecture().organisationDuSujet(voisin, "cheffe")).isEmpty();
        assertThat(lecture().organisationDuSujet(cheffe.locataire(), "inconnu")).isEmpty();
    }

    private static AppartenanceOrganisation appartenance(Utilisateur utilisateur, UUID organisation) {
        return new AppartenanceOrganisation(utilisateur.locataire(), utilisateur.id(), new OrganisationPartenaireId(organisation));
    }
}

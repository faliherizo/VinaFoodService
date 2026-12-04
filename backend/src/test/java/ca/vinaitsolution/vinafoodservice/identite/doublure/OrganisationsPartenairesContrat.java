package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port vers les organisations partenaires, exécuté contre la doublure et contre le module organisation (LSP). */
public interface OrganisationsPartenairesContrat {

    OrganisationsPartenaires organisations();

    /** Inscrit un prestataire du tenant qui dessert aujourd'hui ce site ; rend son identifiant. */
    OrganisationPartenaireId prestataireDesservant(LocataireId locataire, UUID site);

    /** Inscrit un fournisseur du tenant ; rend son identifiant. */
    OrganisationPartenaireId fournisseur(LocataireId locataire);

    /** Un site actif du tenant. */
    UUID site(LocataireId locataire);

    @Test
    default void doitConnaitreLOrganisationEtSesSitesDuJour() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID camp = site(locataire);
        OrganisationPartenaireId prestataire = prestataireDesservant(locataire, camp);

        // Act
        Set<UUID> sites = organisations().sitesDesservis(locataire, prestataire);

        // Assert
        assertThat(sites).containsExactly(camp);
        assertThat(organisations().existe(locataire, prestataire)).isTrue();
    }

    @Test
    default void doitNeDonnerAucunSiteAUnFournisseur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaireId fournisseur = fournisseur(locataire);

        // Act
        Set<UUID> sites = organisations().sitesDesservis(locataire, fournisseur);

        // Assert
        assertThat(sites).isEmpty();
        assertThat(organisations().existe(locataire, fournisseur)).isTrue();
    }

    @Test
    default void doitEchouerFermePourUneOrganisationInconnueOuDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaireId prestataire = prestataireDesservant(locataire, site(locataire));
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        Set<UUID> sites = organisations().sitesDesservis(voisin, prestataire);

        // Assert
        assertThat(sites).isEmpty();
        assertThat(organisations().existe(voisin, prestataire)).isFalse();
        assertThat(organisations().existe(locataire, new OrganisationPartenaireId(UUID.randomUUID()))).isFalse();
    }

    @Test
    default void doitReconnaitreUnFournisseur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaireId fournisseur = fournisseur(locataire);

        // Act
        boolean estFournisseur = organisations().estFournisseur(locataire, fournisseur);

        // Assert
        assertThat(estFournisseur).isTrue();
    }

    @Test
    default void doitNePasPrendreUnPrestatairePourUnFournisseur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaireId prestataire = prestataireDesservant(locataire, site(locataire));

        // Act
        boolean estFournisseur = organisations().estFournisseur(locataire, prestataire);

        // Assert
        assertThat(estFournisseur).isFalse();
    }

    @Test
    default void doitNePasPrendreLeFournisseurDUnAutreTenant() {
        // Arrange
        OrganisationPartenaireId fournisseur = fournisseur(new LocataireId(UUID.randomUUID()));

        // Act
        boolean estFournisseur = organisations().estFournisseur(new LocataireId(UUID.randomUUID()), fournisseur);

        // Assert
        assertThat(estFournisseur).isFalse();
    }

    @Test
    default void doitNePasPrendreUneOrganisationInconnuePourUnFournisseur() {
        // Act
        boolean estFournisseur = organisations().estFournisseur(new LocataireId(UUID.randomUUID()),
                new OrganisationPartenaireId(UUID.randomUUID()));

        // Assert
        assertThat(estFournisseur).isFalse();
    }
}

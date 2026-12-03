package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.EmetteurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port des fournisseurs d'identité, exécuté contre la doublure et contre PostgreSQL. */
public interface FournisseurIdentiteContrat {

    FournisseurIdentiteRepository fournisseurs();

    /** Inscrit un tenant au registre. */
    LocataireId tenant();

    private static String emetteur() {
        return "https://idp.exemple.ca/" + UUID.randomUUID();
    }

    @Test
    default void doitRelireLeFournisseurEnregistre() {
        // Arrange
        FournisseurIdentite fournisseur = FournisseurFabrique.actif(tenant(), emetteur());

        // Act
        fournisseurs().enregistrer(fournisseur);

        // Assert
        assertThat(fournisseurs().charger(fournisseur.locataire())).contains(fournisseur);
    }

    @Test
    default void doitRemplacerLeFournisseurDuTenant() {
        // Arrange
        LocataireId tenant = tenant();
        fournisseurs().enregistrer(FournisseurFabrique.actif(tenant, emetteur()));
        FournisseurIdentite nouveau = FournisseurFabrique.fournisseur(tenant, emetteur(), false);

        // Act
        fournisseurs().enregistrer(nouveau);

        // Assert
        assertThat(fournisseurs().charger(tenant)).contains(nouveau);
    }

    @Test
    default void doitRefuserLEmetteurDUnAutreTenant() {
        // Arrange
        String emetteur = emetteur();
        fournisseurs().enregistrer(FournisseurFabrique.actif(tenant(), emetteur));
        FournisseurIdentite doublon = FournisseurFabrique.actif(tenant(), emetteur);

        // Act & Assert
        assertThatExceptionOfType(EmetteurDejaUtilise.class).isThrownBy(() -> fournisseurs().enregistrer(doublon));
    }

    @Test
    default void doitRefuserUnTenantNonInscrit() {
        // Arrange
        FournisseurIdentite orphelin = FournisseurFabrique.actif(new LocataireId(UUID.randomUUID()), emetteur());

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> fournisseurs().enregistrer(orphelin));
    }

    @Test
    default void doitNeRienRendreSansFournisseur() {
        // Act
        Optional<FournisseurIdentite> absent = fournisseurs().charger(tenant());

        // Assert
        assertThat(absent).isEmpty();
    }
}

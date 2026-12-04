package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port publié {@link DenombrementSites} (VF-32), exécuté contre la doublure et contre PostgreSQL (LSP) : un site compte au
 * jour où sa période d'activité le couvre (ouverture incluse, fermeture exclue), dans son seul tenant.
 */
public interface DenombrementSitesContrat {

    LocalDate JOUR = LocalDate.parse("2026-03-03");

    DenombrementSites denombrement();

    InstallationRepository installations();

    /** Site ouvert du {@code debut} inclus à la {@code fin} exclue (absente : toujours ouvert). */
    private void site(LocataireId locataire, String code, LocalDate debut, LocalDate fin) {
        Implantation ouverte = Implantation.ouverteLe(debut, OrganisationFabrique.FUSEAU);
        installations().ajouter(new Installation(new CleInstallation(locataire, new InstallationId(UUID.randomUUID())),
                OrganisationFabrique.description(code), fin == null ? ouverte : ouverte.fermeeLe(fin),
                Revision.initiale(OrganisationFabrique.AUTEUR, OrganisationFabrique.CREATION)));
    }

    @Test
    default void doitCompterLesSitesOuvertsCeJour() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        site(locataire, "CAMP", JOUR.minusYears(1), null);
        site(locataire, "CAF", JOUR, null);
        site(locataire, "FERME-APRES", JOUR.minusYears(1), JOUR.plusDays(1));

        // Act
        long actifs = denombrement().actifsLe(locataire, JOUR);

        // Assert
        assertThat(actifs).isEqualTo(3);
    }

    @Test
    default void doitIgnorerUnSiteFermeCeJourOuPasEncoreOuvert() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        site(locataire, "FERME", JOUR.minusYears(1), JOUR);
        site(locataire, "FUTUR", JOUR.plusDays(1), null);

        // Act
        long actifs = denombrement().actifsLe(locataire, JOUR);

        // Assert
        assertThat(actifs).isZero();
    }

    @Test
    default void doitNeCompterAucunSiteDUnAutreTenant() {
        // Arrange
        site(new LocataireId(UUID.randomUUID()), "CAMP", JOUR.minusYears(1), null);

        // Act
        long actifs = denombrement().actifsLe(new LocataireId(UUID.randomUUID()), JOUR);

        // Assert
        assertThat(actifs).isZero();
    }
}

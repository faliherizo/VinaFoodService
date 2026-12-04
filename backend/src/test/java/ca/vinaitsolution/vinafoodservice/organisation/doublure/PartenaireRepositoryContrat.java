package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des partenaires et de leurs affectations, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface PartenaireRepositoryContrat {

    PartenaireRepository partenaires();

    AffectationRepository affectations();

    InstallationRepository installations();

    @Test
    default void doitRelireUnPartenaireAvecSonNumeroExterne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaire fournisseur = new OrganisationPartenaire(new PartenaireId(UUID.randomUUID()), locataire,
                NaturePartenaire.FOURNISSEUR, OrganisationFabrique.description("DIST-NORD"), Optional.of(new NumeroExterne("F-0042")));
        partenaires().ajouter(fournisseur);

        // Act
        Optional<OrganisationPartenaire> relu = partenaires().charger(locataire, fournisseur.id());

        // Assert
        assertThat(relu).contains(fournisseur);
    }

    @Test
    default void doitIgnorerUnPartenaireDUnAutreTenant() {
        // Arrange
        OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(new LocataireId(UUID.randomUUID()),
                NaturePartenaire.PRESTATAIRE, "BOREALE");
        partenaires().ajouter(prestataire);

        // Act
        Optional<OrganisationPartenaire> relu = partenaires().charger(new LocataireId(UUID.randomUUID()), prestataire.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDePartenaireDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        partenaires().ajouter(OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE"));
        OrganisationPartenaire doublon = OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "BOREALE");

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> partenaires().ajouter(doublon))
                .extracting(CodeDejaUtilise::code).isEqualTo(CodeDejaUtilise.PARTENAIRE);
    }

    @Test
    default void doitRelireLaFinDUneAffectationSousSonPartenaire() {
        // Arrange
        AffectationSite affectation = affectationEnregistree();
        AffectationSite terminee = affectation.terminer(LocalDate.parse("2027-01-01"));
        affectations().terminer(terminee);

        // Act
        Optional<AffectationSite> relue = affectations().charger(affectation.locataire(), affectation.partenaire(), affectation.id());

        // Assert
        assertThat(relue).contains(terminee);
    }

    @Test
    default void doitRefuserUneSecondeFinMemeConcurrente() {
        // Arrange
        AffectationSite affectation = affectationEnregistree();
        affectations().terminer(affectation.terminer(LocalDate.parse("2027-01-01")));
        AffectationSite concurrente = affectation.terminer(LocalDate.parse("2026-06-01"));

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> affectations().terminer(concurrente))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.TERMINEE);
    }

    @Test
    default void doitIgnorerUneAffectationChargeeSousUnAutrePartenaire() {
        // Arrange
        AffectationSite affectation = affectationEnregistree();

        // Act
        Optional<AffectationSite> relue = affectations().charger(affectation.locataire(), new PartenaireId(UUID.randomUUID()),
                affectation.id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitListerLesAffectationsDuPartenaireAuSite() {
        // Arrange
        AffectationSite affectation = affectationEnregistree();

        // Act
        List<AffectationSite> auSite = affectations().duPartenaireAuSite(affectation.locataire(), affectation.partenaire(),
                affectation.installation());

        // Assert
        assertThat(auSite).containsExactly(affectation);
    }

    @Test
    default void doitListerLesAffectationsDeTousLesPrestatairesDuSiteParDebut() {
        // Arrange
        AffectationSite premiere = affectationEnregistree();
        OrganisationPartenaire autre = OrganisationFabrique.partenaire(premiere.locataire(), NaturePartenaire.PRESTATAIRE, "AUTRE");
        partenaires().ajouter(autre);
        AffectationSite seconde = new AffectationSite(new AffectationId(UUID.randomUUID()), premiere.locataire(), autre.id(),
                premiere.installation(), OrganisationFabrique.periode("2026-06-01", "2026-09-01"));
        affectations().ajouter(seconde);
        Installation ailleurs = OrganisationFabrique.installation(premiere.locataire(), "CAF");
        installations().ajouter(ailleurs);
        affectations().ajouter(new AffectationSite(new AffectationId(UUID.randomUUID()), premiere.locataire(), autre.id(),
                ailleurs.id(), OrganisationFabrique.periode("2026-01-01", null)));

        // Act
        List<AffectationSite> duSite = affectations().duSite(premiere.locataire(), premiere.installation());

        // Assert
        assertThat(duSite).containsExactly(premiere, seconde);
        assertThat(affectations().duSite(new LocataireId(UUID.randomUUID()), premiere.installation())).isEmpty();
    }

    private AffectationSite affectationEnregistree() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Installation site = OrganisationFabrique.installation(locataire, "CAMP");
        installations().ajouter(site);
        OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE");
        partenaires().ajouter(prestataire);
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", null), List.of());
        affectations().ajouter(affectation);
        return affectation;
    }
}

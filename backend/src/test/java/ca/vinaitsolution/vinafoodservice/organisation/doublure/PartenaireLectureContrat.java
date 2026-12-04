package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.EtatAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat du port de lecture des partenaires, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface PartenaireLectureContrat {

    LocalDate AUJOURDHUI = LocalDate.parse("2026-06-01");

    PartenaireLecture lecture();

    PartenaireRepository partenaires();

    AffectationRepository affectations();

    InstallationRepository installations();

    @Test
    default void doitListerLesPartenairesDuTenantParCode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        partenaires().ajouter(OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE"));
        partenaires().ajouter(OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "ACME"));
        partenaires().ajouter(OrganisationFabrique.partenaire(new LocataireId(UUID.randomUUID()), NaturePartenaire.FOURNISSEUR, "AAA"));

        // Act
        List<PartenaireVue> vues = lecture().partenaires(locataire);

        // Assert
        assertThat(vues).extracting(PartenaireVue::code, PartenaireVue::nature)
                .containsExactly(tuple("ACME", "FOURNISSEUR"),
                        tuple("BOREALE", "PRESTATAIRE"));
    }

    @Test
    default void doitBornerLaListeDesPartenaires() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        IntStream.rangeClosed(0, ReferentielBorne.MAXIMUM).forEach(rang -> partenaires().ajouter(
                OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "F-%03d".formatted(rang))));

        // Act
        List<PartenaireVue> vues = lecture().partenaires(locataire);

        // Assert
        assertThat(vues).hasSize(ReferentielBorne.MAXIMUM).last().extracting(PartenaireVue::code).isEqualTo("F-199");
    }

    @Test
    default void doitListerLesAffectationsLesPlusRecentesDAbordAvecLeurEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaire prestataire = prestataire(locataire);
        AffectationSite passee = affecter(prestataire, "2026-01-01", "2026-03-01");
        AffectationSite future = affecter(prestataire, "2026-09-01", null);

        // Act
        List<AffectationVue> vues = lecture().affectations(locataire, prestataire.id(), AUJOURDHUI);

        // Assert
        assertThat(vues).containsExactly(
                new AffectationVue(future.id().valeur(), future.installation().valeur(), LocalDate.parse("2026-09-01"),
                        Optional.empty(), EtatAffectation.A_VENIR),
                new AffectationVue(passee.id().valeur(), passee.installation().valeur(), LocalDate.parse("2026-01-01"),
                        Optional.of(LocalDate.parse("2026-03-01")), EtatAffectation.TERMINEE));
    }

    @Test
    default void doitRendreLesSitesDesservisAuJourFinExclue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaire prestataire = prestataire(locataire);
        affecter(prestataire, "2026-01-01", "2026-03-01");
        affecter(prestataire, "2026-02-01", "2026-06-01");
        affecter(prestataire, "2026-09-01", null);
        AffectationSite ouverte = affecter(prestataire, "2026-04-01", null);
        AffectationSite bornee = affecter(prestataire, "2026-05-01", "2026-06-02");
        AffectationSite duJour = affecter(prestataire, "2026-06-01", null);

        // Act
        Set<UUID> sites = lecture().sitesDesservis(locataire, prestataire.id(), AUJOURDHUI);

        // Assert
        assertThat(sites).containsExactlyInAnyOrder(ouverte.installation().valeur(), bornee.installation().valeur(),
                duJour.installation().valeur());
    }

    @Test
    default void doitRendreVidePourUnPartenaireInconnu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PartenaireId inconnu = new PartenaireId(UUID.randomUUID());

        // Act
        List<AffectationVue> vues = lecture().affectations(locataire, inconnu, AUJOURDHUI);

        // Assert
        assertThat(vues).isEmpty();
        assertThat(lecture().partenaire(locataire, inconnu)).isEmpty();
        assertThat(lecture().sitesDesservis(locataire, inconnu, AUJOURDHUI)).isEmpty();
    }

    @Test
    default void doitTaireLesPartenairesEtAffectationsDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OrganisationPartenaire prestataire = prestataire(locataire);
        affecter(prestataire, "2026-01-01", null);
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        List<AffectationVue> vues = lecture().affectations(voisin, prestataire.id(), AUJOURDHUI);

        // Assert
        assertThat(vues).isEmpty();
        assertThat(lecture().partenaire(voisin, prestataire.id())).isEmpty();
        assertThat(lecture().sitesDesservis(voisin, prestataire.id(), AUJOURDHUI)).isEmpty();
    }

    private OrganisationPartenaire prestataire(LocataireId locataire) {
        OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE");
        partenaires().ajouter(prestataire);
        return prestataire;
    }

    private AffectationSite affecter(OrganisationPartenaire prestataire, String debut, String fin) {
        Installation site = OrganisationFabrique.installation(prestataire.locataire(), "S-" + debut.replace("-", ""));
        installations().ajouter(site);
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode(debut, fin), List.of());
        affectations().ajouter(affectation);
        return affectation;
    }
}

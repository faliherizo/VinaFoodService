package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des partenaires sur PostgreSQL réel : « en cours » s'évalue au jour de l'horloge de la plateforme. */
class RepertoirePartenairesAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private RepertoirePartenaires repertoire;

    @Autowired
    private PartenaireRepository partenaires;

    @Autowired
    private AffectationRepository affectations;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private Horloge horloge;

    private OrganisationPartenaire prestataire;

    @BeforeEach
    void inscrireUnPrestataire() {
        prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE");
        partenaires.ajouter(prestataire);
    }

    @Test
    void doitRendreLePartenaireDuTenant() {
        // Act
        Optional<PartenaireVue> vue = repertoire.partenaire(locataire, prestataire.id().valeur().toString());

        // Assert
        assertThat(vue).get().extracting(PartenaireVue::nature).isEqualTo("PRESTATAIRE");
    }

    @Test
    void doitRendreLesSitesDesservisAujourdhuiSeulement() {
        // Arrange
        LocalDate aujourdhui = horloge.aujourdhui();
        AffectationSite enCours = affecter("EN-COURS", new PeriodeAffectation(aujourdhui.minusDays(10), Optional.empty()));
        affecter("FINIE", new PeriodeAffectation(aujourdhui.minusDays(10), Optional.of(aujourdhui)));

        // Act
        Set<UUID> sites = repertoire.sitesDesservis(locataire, prestataire.id().valeur().toString());

        // Assert
        assertThat(sites).containsExactly(enCours.installation().valeur());
    }

    @Test
    void doitIgnorerUnIdentifiantMalFormePourLesSites() {
        // Act
        Set<UUID> sites = repertoire.sitesDesservis(locataire, "pas-un-uuid");

        // Assert
        assertThat(sites).isEmpty();
    }

    @Test
    void doitIgnorerUnIdentifiantMalFormePourLePartenaire() {
        // Act
        Optional<PartenaireVue> partenaire = repertoire.partenaire(locataire, "pas-un-uuid");

        // Assert
        assertThat(partenaire).isEmpty();
    }

    @Test
    void doitNeRendreAucunSitePourUnFournisseur() {
        // Arrange
        OrganisationPartenaire fournisseur = OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "DENREES");
        partenaires.ajouter(fournisseur);

        // Act
        Set<UUID> sites = repertoire.sitesDesservis(locataire, fournisseur.id().valeur().toString());

        // Assert
        assertThat(sites).isEmpty();
    }

    private AffectationSite affecter(String code, PeriodeAffectation periode) {
        Installation site = OrganisationFabrique.installation(locataire, code);
        installations.ajouter(site);
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site, periode, List.of());
        affectations.ajouter(affectation);
        return affectation;
    }
}

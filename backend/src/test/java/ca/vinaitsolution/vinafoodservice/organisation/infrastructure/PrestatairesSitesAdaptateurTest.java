package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationPrestataireVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prestataires des sites (VF-24, VF-45) en HQL sur PostgreSQL réel : une ligne par site malgré un recouvrement, bornes de période,
 * isolation. Chaque liste du module tient en une requête, quel que soit le nombre de lignes (VF-63).
 */
class PrestatairesSitesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.parse("2026-06-01");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private PrestatairesSites prestataires;

    @Autowired
    private InstallationLecture lecture;

    @Autowired
    private PartenaireRepository partenaires;

    @Autowired
    private AffectationRepository affectations;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitRetenirLAffectationCommenceeLePlusTardQuandDeuxSeRecouvrent() {
        // Arrange
        Installation camp = site("CAMP");
        OrganisationPartenaire ancien = partenaire(NaturePartenaire.PRESTATAIRE, "ANCIEN");
        OrganisationPartenaire nouveau = partenaire(NaturePartenaire.PRESTATAIRE, "NOUVEAU");
        affecter(ancien, camp, "2026-01-01", null);
        affecter(nouveau, camp, "2026-05-01", null);

        // Act
        List<PrestataireSiteVue> vues = prestataires.prestataires(locataire, JOUR);

        // Assert
        assertThat(vues).containsExactly(new PrestataireSiteVue(camp.id().valeur(), nouveau.id().valeur(), "Structure NOUVEAU"));
    }

    @Test
    void doitIgnorerUneAffectationFinieFutureOuDUnFournisseur() {
        // Arrange
        OrganisationPartenaire prestataire = partenaire(NaturePartenaire.PRESTATAIRE, "BOREALE");
        affecter(prestataire, site("FINIE"), "2026-01-01", "2026-06-01");
        affecter(prestataire, site("FUTURE"), "2026-06-02", null);
        affecter(partenaire(NaturePartenaire.FOURNISSEUR, "DENREES"), site("FOURNIE"), "2026-01-01", null);

        // Act
        List<PrestataireSiteVue> vues = prestataires.prestataires(locataire, JOUR);

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    void doitRendreLesAffectationsQuiTouchentLIntervalleParDebut() {
        // Arrange
        Installation camp = site("CAMP");
        OrganisationPartenaire premier = partenaire(NaturePartenaire.PRESTATAIRE, "PREMIER");
        OrganisationPartenaire second = partenaire(NaturePartenaire.PRESTATAIRE, "SECOND");
        affecter(second, camp, "2026-06-01", null);
        affecter(premier, camp, "2026-02-01", "2026-06-01");
        affecter(premier, camp, "2025-01-01", "2026-01-01");

        // Act
        List<AffectationPrestataireVue> vues = prestataires.affectations(locataire, LocalDate.parse("2026-01-01"), JOUR);

        // Assert
        assertThat(vues).containsExactly(
                new AffectationPrestataireVue(camp.id().valeur(), premier.id().valeur(), "Structure PREMIER", LocalDate.parse("2026-02-01"),
                        Optional.of(JOUR)),
                new AffectationPrestataireVue(camp.id().valeur(), second.id().valeur(), "Structure SECOND", JOUR, Optional.empty()));
    }

    @Test
    void doitTaireLesPrestatairesDUnAutreTenant() {
        // Arrange
        affecter(partenaire(NaturePartenaire.PRESTATAIRE, "BOREALE"), site("CAMP"), "2026-01-01", null);

        // Act
        List<PrestataireSiteVue> vues = prestataires.prestataires(new LocataireId(UUID.randomUUID()), JOUR);

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    void doitListerLesPrestatairesDesSitesEnUneRequete() {
        // Arrange
        OrganisationPartenaire prestataire = partenaire(NaturePartenaire.PRESTATAIRE, "BOREALE");
        IntStream.range(0, 12).forEach(rang -> affecter(prestataire, site("S-%02d".formatted(rang)), "2026-01-01", null));
        mesures.clear();

        // Act
        List<PrestataireSiteVue> vues = prestataires.prestataires(locataire, JOUR);

        // Assert
        assertThat(vues).hasSize(12);
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitListerLesSitesEnUneRequete() {
        // Arrange
        IntStream.range(0, 12).forEach(rang -> site("S-%02d".formatted(rang)));
        mesures.clear();

        // Act
        List<InstallationVue> vues = lecture.lister(locataire, JOUR);

        // Assert
        assertThat(vues).hasSize(12).extracting(InstallationVue::code).isSorted();
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    private Installation site(String code) {
        Installation site = OrganisationFabrique.installation(locataire, code);
        installations.ajouter(site);
        return site;
    }

    private OrganisationPartenaire partenaire(NaturePartenaire nature, String code) {
        OrganisationPartenaire partenaire = OrganisationFabrique.partenaire(locataire, nature, code);
        partenaires.ajouter(partenaire);
        return partenaire;
    }

    /** Écrite sans passer par l'agrégat : la base n'interdit ni le recouvrement ni l'affectation d'un fournisseur. */
    private void affecter(OrganisationPartenaire partenaire, Installation site, String debut, String fin) {
        affectations.ajouter(new AffectationSite(new AffectationId(UUID.randomUUID()), locataire, partenaire.id(), site.id(),
                OrganisationFabrique.periode(debut, fin)));
    }
}

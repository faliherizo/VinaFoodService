package ca.vinaitsolution.vinafoodservice.organisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationChevauchante;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.EtatAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Organisations partenaires et affectations aux sites (VF-01b, CA-1 à CA-4). */
class PartenairesDomaineTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final Installation site = OrganisationFabrique.installation(locataire, "CAMP");
    private final OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE");

    @ParameterizedTest
    @CsvSource({"PRESTATAIRE, true", "FOURNISSEUR, false"})
    void doitLireUneNatureEtDireSiElleDessertDesSites(String texte, boolean dessert) {
        // Act
        NaturePartenaire nature = NaturePartenaire.lire(texte);

        // Assert
        assertThat(nature.name()).isEqualTo(texte);
        assertThat(nature.dessertDesSites()).isEqualTo(dessert);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"prestataire", "TRAITEUR"})
    void doitRefuserUneNatureInconnue(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NaturePartenaire.lire(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("nature", "organisation.partenaire.nature-invalide"));
    }

    @Test
    void doitRetirerLesEspacesDuNumeroExterne() {
        // Act
        NumeroExterne numero = new NumeroExterne("  NEQ 1170000000-A  ");

        // Assert
        assertThat(numero.valeur()).isEqualTo("NEQ 1170000000-A");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "123456789012345678901234567890123456789012345678901", "F-42\u0007"})
    void doitRefuserUnNumeroExterneVideTropLongOuNonImprimable(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroExterne(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("numeroExterne", "organisation.partenaire.numero-externe-invalide"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-01-01", "2025-12-31"})
    void doitRefuserUneFinQuiNeSuitPasLeDebut(String fin) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> OrganisationFabrique.periode("2026-01-01", fin))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("fin", "organisation.affectation.periode-invalide"));
    }

    @ParameterizedTest
    @CsvSource({
        "2026-01-01/-, 2027-01-01/-, true",
        "2026-01-01/2026-06-01, 2026-05-31/-, true",
        "2026-01-01/2026-06-01, 2026-06-01/-, false",
        "2026-06-01/-, 2026-01-01/2026-06-01, false",
        "2026-06-01/2026-07-01, 2026-01-01/2026-02-01, false"})
    void doitDireSiDeuxPeriodesSeChevauchent(String premiere, String seconde, boolean attendu) {
        // Arrange
        PeriodeAffectation periode = periode(premiere);

        // Act
        boolean chevauche = periode.chevauche(periode(seconde));

        // Assert
        assertThat(chevauche).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-06-01/-, 2026-05-31, A_VENIR",
        "2026-06-01/-, 2026-06-01, EN_COURS",
        "2026-06-01/-, 2099-01-01, EN_COURS",
        "2026-06-01/2026-07-01, 2026-06-30, EN_COURS",
        "2026-06-01/2026-07-01, 2026-07-01, TERMINEE"})
    void doitDaterLEtatDUnePeriode(String texte, String jour, EtatAffectation attendu) {
        // Arrange
        PeriodeAffectation periode = periode(texte);

        // Act
        EtatAffectation etat = periode.etatLe(LocalDate.parse(jour));

        // Assert
        assertThat(etat).isEqualTo(attendu);
    }

    @Test
    void doitAffecterUnPrestataireAUnSiteActif() {
        // Act
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", null), List.of());

        // Assert
        assertThat(affectation.partenaire()).isEqualTo(prestataire.id());
        assertThat(affectation.installation()).isEqualTo(site.id());
        assertThat(affectation.locataire()).isEqualTo(locataire);
        assertThat(affectation.periode().estOuverte()).isTrue();
    }

    @Test
    void doitRefuserDAffecterUnFournisseur() {
        // Arrange
        OrganisationPartenaire fournisseur = OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "DIST");

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> fournisseur.affecter(new AffectationId(UUID.randomUUID()),
                site, OrganisationFabrique.periode("2026-01-01", null), List.of()))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.FOURNISSEUR);
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL", "2027-04-01"}, nullValues = "NULL")
    void doitRefuserUneAffectationAuDelaDeLaFermetureFixeeDuSite(String fin) {
        // Arrange
        site.fermer(LocalDate.parse("2027-03-31"), suivante(site));

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> prestataire.affecter(new AffectationId(UUID.randomUUID()),
                site, OrganisationFabrique.periode("2027-01-01", fin), List.of()))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.APRES_FERMETURE);
    }

    @Test
    void doitAccepterUneAffectationTermineeLeJourDeLaFermetureDuSite() {
        // Arrange
        site.fermer(LocalDate.parse("2027-03-31"), suivante(site));

        // Act
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2027-01-01", "2027-03-31"), List.of());

        // Assert
        assertThat(affectation.periode().fin()).contains(LocalDate.parse("2027-03-31"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2019-12-31", "2027-03-31"})
    void doitRefuserUneAffectationQuiCommenceHorsDeLActiviteDuSite(String debut) {
        // Arrange
        site.fermer(LocalDate.parse("2027-03-31"), suivante(site));

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> prestataire.affecter(new AffectationId(UUID.randomUUID()),
                site, OrganisationFabrique.periode(debut, null), List.of()))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.SITE_INACTIF);
    }

    @Test
    void doitRefuserUneAffectationQuiEnChevaucheUneAutre() {
        // Arrange
        AffectationSite existante = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", "2026-07-01"), List.of());

        // Act & Assert
        assertThatExceptionOfType(AffectationChevauchante.class).isThrownBy(() -> prestataire.affecter(
                new AffectationId(UUID.randomUUID()), site, OrganisationFabrique.periode("2026-06-01", null), List.of(existante)));
    }

    @Test
    void doitAccepterUneAffectationQuiSuitLaPrecedente() {
        // Arrange
        AffectationSite precedente = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", "2026-07-01"), List.of());

        // Act
        AffectationSite suivante = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-07-01", null), List.of(precedente));

        // Assert
        assertThat(suivante.periode().debut()).isEqualTo(LocalDate.parse("2026-07-01"));
    }

    @Test
    void doitTerminerUneAffectationOuverte() {
        // Arrange
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", null), List.of());

        // Act
        AffectationSite terminee = affectation.terminer(LocalDate.parse("2026-09-01"));

        // Assert
        assertThat(terminee.periode()).isEqualTo(new PeriodeAffectation(LocalDate.parse("2026-01-01"),
                Optional.of(LocalDate.parse("2026-09-01"))));
        assertThat(terminee.id()).isEqualTo(affectation.id());
    }

    @Test
    void doitRefuserDeTerminerDeuxFoisUneAffectation() {
        // Arrange
        AffectationSite terminee = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", "2026-09-01"), List.of());

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> terminee.terminer(LocalDate.parse("2026-10-01")))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.TERMINEE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-01-01", "2025-06-01"})
    void doitRefuserUneFinQuiNeSuitPasLeDebutDeLAffectation(String fin) {
        // Arrange
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode("2026-01-01", null), List.of());

        // Act & Assert
        assertThatExceptionOfType(AffectationRefusee.class).isThrownBy(() -> affectation.terminer(LocalDate.parse(fin)))
                .extracting(AffectationRefusee::code).isEqualTo(AffectationRefusee.FIN_INVALIDE);
    }

    /** « début/fin », « - » pour une période sans fin. */
    private static PeriodeAffectation periode(String texte) {
        String[] bornes = texte.split("/");
        return OrganisationFabrique.periode(bornes[0], "-".equals(bornes[1]) ? null : bornes[1]);
    }

    /** Modification préparée sur la version courante du site. */
    private static Modification suivante(Installation site) {
        return OrganisationFabrique.surLaVersionCourante(site, OrganisationFabrique.CREATION);
    }
}

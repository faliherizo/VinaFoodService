package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.RepertoireDenreesMemoire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.approvisionnement.adaptateur.AchatsPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur.FournisseursPilotageAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Couches anticorruption du pilotage vers l'organisation, l'approvisionnement et le catalogue (VF-51) : un nom par fournisseur, et un
 * rapport refusé plutôt que tronqué au-delà des denrées que le catalogue lit en une fois.
 */
class LecturesFournisseursEtAchatsTest {

    private static final UUID SITE = UUID.randomUUID();
    private static final CriteresFenetre FENETRE = new CriteresFenetre(Set.of(SITE),
            new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PartenaireMemoire partenaires = new PartenaireMemoire();

    private void inscrire(UUID id, String code, String nom) {
        partenaires.ajouter(new OrganisationPartenaire(new PartenaireId(id), locataire, NaturePartenaire.FOURNISSEUR,
                new Description(new CodeStructure(code), new NomStructure(nom)), Optional.empty()));
    }

    private static AchatsPilotageAdaptateur achatsDe(int denrees) {
        AchatsPublies publies = (tenant, demande) -> IntStream.range(0, denrees).mapToObj(rang -> new AchatPublieVue(SITE,
                new UUID(1, 1), new UUID(2, rang), "Denrée " + rang, BigDecimal.TEN)).toList();
        return new AchatsPilotageAdaptateur(publies, new RepertoireDenreesMemoire(new DenreeRepositoryMemoire()));
    }

    @Test
    void doitGarderLePremierNomDUnFournisseurRenduDeuxFois() {
        // Arrange
        UUID nord = UUID.randomUUID();
        UUID sud = UUID.randomUUID();
        inscrire(nord, "A1", "Fournisseur Nord");
        inscrire(nord, "B1", "Fournisseur Nord (ancien nom)");
        inscrire(sud, "C1", "Fournisseur Sud");

        // Act
        Map<UUID, String> noms = new FournisseursPilotageAdaptateur(partenaires).noms(locataire);

        // Assert
        assertThat(noms).containsExactlyInAnyOrderEntriesOf(Map.of(nord, "Fournisseur Nord", sud, "Fournisseur Sud"));
    }

    @Test
    void doitRendreLesAchatsJusquALaBorneDuCatalogue() {
        // Act
        List<AchatPilotageVue> achats = achatsDe(RepertoireDenrees.IDENTIFIANTS_MAX).achats(locataire, FENETRE);

        // Assert
        assertThat(achats).hasSize(RepertoireDenrees.IDENTIFIANTS_MAX);
    }

    @Test
    void doitRefuserLeRapportDUneDenreeDePlusQueLaBorneDuCatalogue() {
        // Arrange
        AchatsPilotageAdaptateur achats = achatsDe(RepertoireDenrees.IDENTIFIANTS_MAX + 1);

        // Act & Assert
        assertThatExceptionOfType(RapportTropVaste.class).isThrownBy(() -> achats.achats(locataire, FENETRE));
    }
}

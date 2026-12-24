package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.publication.adaptateur.TarifsPubliesAdaptateur;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** La publication des fournisseurs par site ignore les identifiants de site absents ou mal formés (contrat du port). */
class TarifsPubliesAdaptateurTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 6, 1);

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final LectureTarificationFixe contrats = new LectureTarificationFixe(locataire);
    private final TarifsPubliesAdaptateur tarifs = new TarifsPubliesAdaptateur(contrats, (tenant, articles, jour) -> Map.of());

    @Test
    void doitRegrouperLesFournisseursParSiteEnIgnorantLesSitesMalFormes() {
        // Arrange
        UUID sansContrat = UUID.randomUUID();
        Set<String> sites = new HashSet<>();
        sites.add(LectureTarificationFixe.CAMP.valeur().toString());
        sites.add(sansContrat.toString());
        sites.add("pas-un-uuid");
        sites.add(null);

        // Act
        Map<UUID, Set<UUID>> parSite = tarifs.fournisseursDesservantParSite(locataire, sites, JOUR);

        // Assert
        assertThat(parSite).containsExactly(Map.entry(LectureTarificationFixe.CAMP.valeur(),
                Set.of(LectureTarificationFixe.CONTRAT.fournisseurId())));
        assertThat(contrats.appels()).containsExactly(List.of("parSite", locataire,
                Set.of(LectureTarificationFixe.CAMP, new SiteId(sansContrat)), JOUR));
    }

    /** VF-87 : un site desservi par plus de 200 fournisseurs est refusé (422) plutôt que tronqué, pour l'approvisionnement comme le coût. */
    @Test
    void doitRefuserUnSiteDesserviParPlusDeDeuxCentsFournisseurs() {
        // Arrange
        IntStream.rangeClosed(1, ReferentielBorne.MAXIMUM).forEach(rang -> contrats.inscrire(locataire,
                new FournisseurId(UUID.randomUUID()), JOUR, LectureTarificationFixe.CAMP));
        String camp = LectureTarificationFixe.CAMP.valeur().toString();

        // Act & Assert
        assertThatExceptionOfType(FournisseursVisiblesTropNombreux.class)
                .isThrownBy(() -> tarifs.fournisseursDesservant(locataire, camp, JOUR));
    }
}

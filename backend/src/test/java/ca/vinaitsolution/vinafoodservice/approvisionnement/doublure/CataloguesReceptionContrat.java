package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des catalogues offerts au constat (VF-91), exécuté contre les doublures et contre les ports publiés des modules organisation et
 * catalogue : lieux de stockage du seul site demandé, denrées actives trouvées par leur nom ou leur code avec leur unité principale.
 */
public interface CataloguesReceptionContrat {

    LieuxApprovisionnement lieux();

    DenreesSubstituables denrees();

    LocataireId locataire();

    SiteId site();

    SiteId autreSite();

    /** Range un lieu au site ; rend son identifiant. */
    UUID ranger(SiteId site, String code, String nom);

    /** Inscrit une denrée du tenant dans l'unité principale donnée ; rend son identifiant. */
    UUID repertorier(String code, String nom, UUID unite, boolean estActive);

    @Test
    default void doitRendreLesLieuxDuSeulSiteDemande() {
        // Arrange
        UUID chambre = ranger(site(), "CF-1", "Chambre froide");
        UUID sec = ranger(site(), "SEC", "Réserve sèche");
        ranger(autreSite(), "AILLEURS", "Ailleurs");

        // Act
        List<LieuReceptionVue> lieux = lieux().lieux(locataire(), site());

        // Assert
        assertThat(lieux).containsExactlyInAnyOrder(new LieuReceptionVue(chambre, "CF-1", "Chambre froide"),
                new LieuReceptionVue(sec, "SEC", "Réserve sèche"));
        assertThat(lieux().lieux(new LocataireId(UUID.randomUUID()), site())).isEmpty();
        assertThat(lieux().lieux(locataire(), new SiteId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitTrouverLesDenreesActivesParLeurNomOuLeurCode() {
        // Arrange
        UUID litre = UUID.randomUUID();
        UUID entier = repertorier("LAI-325", "Lait entier 3,25 %", litre, true);
        UUID creme = repertorier("CRE-35", "Crème 35 %", litre, true);
        repertorier("LAI-RET", "Lait retiré", litre, false);

        // Act
        Map<DenreeId, ConversionsDenree> parNom = denrees().rechercher(locataire(), "lait entier");
        Map<DenreeId, ConversionsDenree> parCode = denrees().rechercher(locataire(), "cre-35");

        // Assert
        assertThat(parNom).containsOnlyKeys(new DenreeId(entier));
        assertThat(parNom.get(new DenreeId(entier))).satisfies(denree -> {
            assertThat(denree.nom()).isEqualTo("Lait entier 3,25 %");
            assertThat(denree.unitePrincipale()).isEqualTo(new UniteId(litre));
        });
        assertThat(parCode).containsOnlyKeys(new DenreeId(creme));
        assertThat(denrees().rechercher(locataire(), "retiré")).isEmpty();
        assertThat(denrees().rechercher(new LocataireId(UUID.randomUUID()), "lait")).isEmpty();
    }

    @Test
    default void doitBornerLesPropositions() {
        // Arrange
        UUID unite = UUID.randomUUID();
        IntStream.range(0, DenreesSubstituables.PROPOSITIONS_MAX + 3).forEach(rang -> repertorier("FRO-" + rang, "Fromage " + rang, unite,
                true));

        // Act
        Map<DenreeId, ConversionsDenree> trouvees = denrees().rechercher(locataire(), "fromage");

        // Assert
        assertThat(trouvees).hasSize(DenreesSubstituables.PROPOSITIONS_MAX);
    }
}

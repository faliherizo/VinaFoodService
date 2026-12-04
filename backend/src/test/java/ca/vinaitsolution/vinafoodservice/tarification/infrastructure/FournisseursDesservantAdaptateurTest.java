package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Fournisseurs des contrats non échus qui desservent un des sites d'un chef de site (VF-03b, CA-8), sur PostgreSQL. */
class FournisseursDesservantAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 4);

    @Autowired
    private ContratLecture contrats;

    private final UUID locataire = UUID.randomUUID();
    private final UUID camp = UUID.randomUUID();

    @Test
    void doitRetenirLesFournisseursDesContratsEnCoursOuAVenirDuSite() {
        // Arrange
        UUID enCours = contrat("EN-COURS", AUJOURDHUI, camp);
        UUID aVenir = contrat("A-VENIR", AUJOURDHUI.plusYears(1), camp);
        contrat("ECHU", AUJOURDHUI.minusDays(1), camp);
        contrat("AUTRE-SITE", AUJOURDHUI, UUID.randomUUID());

        // Act
        Set<FournisseurId> fournisseurs = contrats.fournisseursDesservant(new LocataireId(locataire), Set.of(new SiteId(camp)), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).containsExactlyInAnyOrder(new FournisseurId(enCours), new FournisseurId(aVenir));
    }

    @Test
    void doitNeRienRetenirSansSiteNiDansUnAutreTenant() {
        // Arrange
        contrat("EN-COURS", AUJOURDHUI, camp);

        // Act
        Set<FournisseurId> sansSite = contrats.fournisseursDesservant(new LocataireId(locataire), Set.of(), AUJOURDHUI);

        // Assert
        assertThat(sansSite).isEmpty();
        assertThat(contrats.fournisseursDesservant(new LocataireId(UUID.randomUUID()), Set.of(new SiteId(camp)), AUJOURDHUI)).isEmpty();
    }

    /** Un contrat d'un fournisseur propre, jusqu'à {@code fin}, desservant ce site ; rend le fournisseur. */
    private UUID contrat(String numero, LocalDate fin, UUID site) {
        UUID fournisseur = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO tarification.contrat (locataire_id, id, fournisseur_id, numero, debut, fin, cree_par, cree_le, "
                        + "modifie_par, modifie_le) VALUES (:l, :id, :f, :n, DATE '2020-01-01', :fin, 'essai', now(), 'essai', now())")
                .param("l", locataire).param("id", id).param("f", fournisseur).param("n", numero).param("fin", fin).update();
        proprietaire().sql("INSERT INTO tarification.site_contrat (locataire_id, contrat_id, site_id) VALUES (:l, :id, :s)")
                .param("l", locataire).param("id", id).param("s", site).update();
        return fournisseur;
    }
}

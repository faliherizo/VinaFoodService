package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CycleCommandeContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Cycle de vie des commandes contre PostgreSQL réel, sous la RLS du tenant (VF-92, ADR 0206) : contrat partagé avec la doublure, puis
 * ce que seule la base tient : statut reçu ou reçu partiellement tiré des réceptions attestées, garde des déclencheurs.
 */
class CycleCommandeAdaptateurTest extends IntegrationPostgres implements CycleCommandeContrat {

    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private CommandeRepository commandes;

    @Autowired
    private CommandeLecture lecture;

    @Autowired
    private AvenantRepository avenants;

    @Autowired
    private ReceptionRepository receptions;

    @Override
    public CommandeRepository commandes() {
        return commandes;
    }

    @Override
    public CommandeLecture lecture() {
        return lecture;
    }

    @Override
    public AvenantRepository avenants() {
        return avenants;
    }

    @Override
    public CommandeFabrique fabrique() {
        return fabrique;
    }

    @Test
    void doitDeriverRecuePartiellementDUneReceptionAvecReliquat() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2), true);
        receptions.enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        String partielle = statutDe(commande);

        // Assert
        assertThat(partielle).isEqualTo("RECUE_PARTIELLEMENT");
        assertThat(statut(commande.locataire(), StatutCommandeFournisseur.RECUE_PARTIELLEMENT).elements()).extracting(CommandeVue::id)
                .containsExactly(commande.id().valeur());
        assertThat(statut(commande.locataire(), StatutCommandeFournisseur.ENVOYEE).total()).isZero();
        assertThat(statut(commande.locataire(), StatutCommandeFournisseur.RECUE).total()).isZero();
    }

    @Test
    void doitDeriverRecueDUneReceptionAttesteeSansReliquat() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        String recue = statutDe(commande);

        // Assert
        assertThat(recue).isEqualTo("RECUE");
        assertThat(statut(commande.locataire(), StatutCommandeFournisseur.RECUE).elements()).extracting(CommandeVue::id)
                .containsExactly(commande.id().valeur());
        assertThat(statut(commande.locataire(), StatutCommandeFournisseur.RECUE_PARTIELLEMENT).total()).isZero();
    }

    @Test
    void doitRefuserUnChangementDeLigneDUneCommandeEnvoyeeHorsAvenant() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        JdbcClient base = proprietaire();

        // Act & Assert
        assertThatThrownBy(() -> base.sql("UPDATE approvisionnement.ligne_commande SET commandee = 9 WHERE locataire_id = :t "
                + "AND commande_id = :c").param("t", commande.locataire().valeur()).param("c", commande.id().valeur()).update())
                .hasMessageContaining("ligne");
    }

    @Test
    void doitRefuserDeChangerUneCommandeAnnulee() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        modifier(commande, "etat = 'ANNULEE', annulee_par = 'conseiller', annulee_le = now(), motif_annulation = 'Site fermé'");

        // Act & Assert
        assertThatThrownBy(() -> modifier(commande, "motif_annulation = 'Autre motif'")).hasMessageContaining("ANNULEE → ANNULEE");
    }

    @Test
    void doitRefuserDeReecrireUneCommandeConfirmeeSansLaRenvoyerNiLAnnuler() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        modifier(commande, "etat = 'CONFIRMEE', confirmee_par = 'conseiller', confirmee_le = now(), confirmation_origine = 'INTERNE'");

        // Act & Assert
        assertThatThrownBy(() -> modifier(commande, "confirmee_le = now()")).hasMessageContaining("CONFIRMEE → CONFIRMEE");
    }

    @Test
    void doitRefuserDeSauterUnNumeroDAvenant() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));

        // Act & Assert
        assertThatThrownBy(() -> modifier(commande, "avenant = 2")).hasMessageContaining("avenant 0 → 2");
    }

    /** Écriture directe de la commande, hors du domaine : seuls les déclencheurs la gardent. */
    private void modifier(CommandeFournisseur commande, String affectations) {
        proprietaire().sql("UPDATE approvisionnement.commande SET " + affectations + " WHERE locataire_id = :t AND id = :c")
                .param("t", commande.locataire().valeur()).param("c", commande.id().valeur()).update();
    }

    private String statutDe(CommandeFournisseur commande) {
        return lecture.commande(commande.locataire(), commande.id()).orElseThrow().commande().bilan().statut();
    }
}

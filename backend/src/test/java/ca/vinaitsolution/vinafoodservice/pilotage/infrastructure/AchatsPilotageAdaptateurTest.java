package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AchatsPilotageContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Le contrat des achats vus du pilotage sur PostgreSQL (VF-51) : port publié de l'approvisionnement (réceptions attestées, dernier
 * constat, prix de la substitution) et familles lues au catalogue ; RLS.
 */
class AchatsPilotageAdaptateurTest extends IntegrationPostgres implements AchatsPilotageContrat {

    private static final AtomicInteger NUMEROS = new AtomicInteger();

    @Autowired
    private AchatsPilotage achats;

    private final JdbcClient base = proprietaire();

    @Override
    public AchatsPilotage achats() {
        return achats;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void recevoir(LocataireId locataire, Recu recu) {
        UUID reception = commande(locataire, recu);
        constat(locataire, reception, recu.denree(), new Constat(1, recu.gardee(), BigDecimal.ZERO, null));
        attester(locataire, reception);
    }

    @Override
    public void classer(LocataireId locataire, UUID denree, UUID famille) {
        base.sql("""
                INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id)
                VALUES (:t, :id, :code, 'Farine', :famille, gen_random_uuid())
                """).param("t", locataire.valeur()).param("id", denree).param("code", "D" + NUMEROS.incrementAndGet())
                .param("famille", famille).update();
    }

    @Test
    void doitRetenirLeDernierConstatLePrixDeSubstitutionEtLesSeulesReceptionsAttestees() {
        // Arrange
        LocataireId locataire = tenant();
        UUID site = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        Recu recu = new Recu(site, UUID.randomUUID(), denree, LocalDate.of(2026, 11, 10), BigDecimal.ONE, new BigDecimal("10"));
        UUID reception = commande(locataire, recu);
        constat(locataire, reception, denree, new Constat(1, new BigDecimal("9"), BigDecimal.ZERO, null));
        constat(locataire, reception, denree, new Constat(2, new BigDecimal("5"), new BigDecimal("1"), new BigDecimal("12")));
        attester(locataire, reception);
        UUID enCours = commande(locataire, new Recu(site, recu.fournisseur(), denree, recu.livreeLe(), BigDecimal.ONE,
                new BigDecimal("10")));
        constat(locataire, enCours, denree, new Constat(1, new BigDecimal("100"), BigDecimal.ZERO, null));

        // Act
        List<AchatPilotageVue> lus = achats.achats(locataire, new CriteresFenetre(Set.of(site), NOVEMBRE));

        // Assert
        assertThat(lus).singleElement().satisfies(achat -> {
            assertThat(achat.montant()).isEqualByComparingTo("48");
            assertThat(achat.denree().nom()).isEqualTo("Denrée reçue");
        });
    }

    /** Constat d'un article : rang, livrée, retournée, prix de substitution. */
    private record Constat(int rang, BigDecimal livree, BigDecimal retournee, BigDecimal prixSubstitution) {
    }

    private UUID commande(LocataireId locataire, Recu recu) {
        UUID commande = UUID.randomUUID();
        UUID reception = UUID.randomUUID();
        base.sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au, livraison_le,
                                                        etat, version, prepare_par, prepare_le, modifie_par, modifie_le, envoyee_le)
                VALUES (:t, :id, :numero, :site, :fournisseur, :jour, :jour, :jour, 'ENVOYEE', 0, 'essai', now(), 'essai', now(), now())
                """).param("t", locataire.valeur()).param("id", commande).param("numero", "C-E-" + NUMEROS.incrementAndGet())
                .param("site", recu.site()).param("fournisseur", recu.fournisseur()).param("jour", recu.livreeLe()).update();
        base.sql("""
                INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id,
                                                              code_produit, format, facteur, besoin_menus, stock, en_attente, proposee,
                                                              commandee, prix)
                VALUES (:t, :commande, :denree, 'Denrée reçue', gen_random_uuid(), gen_random_uuid(), 'P-1', 'Sac 10 kg', 1, 0, 0, 0, 1, 1,
                        :prix)
                """).param("t", locataire.valeur()).param("commande", commande).param("denree", recu.denree())
                .param("prix", recu.prix()).update();
        base.sql("""
                INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version, commencee_par,
                                                         commencee_le, modifie_par, modifie_le)
                VALUES (:t, :id, :commande, 'BL-1', :jour, 'EN_COURS', 0, 'essai', now(), 'essai', now())
                """).param("t", locataire.valeur()).param("id", reception).param("commande", commande).param("jour", recu.livreeLe())
                .update();
        return reception;
    }

    private void attester(LocataireId locataire, UUID reception) {
        base.sql("""
                UPDATE approvisionnement.reception SET etat = 'ATTESTEE', version = 1, attestee_par = 'essai', attestee_le = now()
                WHERE locataire_id = :t AND id = :id
                """).param("t", locataire.valeur()).param("id", reception).update();
    }

    private void constat(LocataireId locataire, UUID reception, UUID denree, Constat constat) {
        boolean substitution = constat.prixSubstitution() != null;
        base.sql("""
                INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree,
                                                                 quantite_retournee, motif_retour_id, substitution, prix_substitution,
                                                                 substitution_acceptee, saisi_par, saisi_le)
                VALUES (:t, :reception, :denree, :rang, :livree, :retournee, :motif, :substitution, :prix, :acceptee, 'essai', now())
                """).param("t", locataire.valeur()).param("reception", reception).param("denree", denree).param("rang", constat.rang())
                .param("livree", constat.livree()).param("retournee", constat.retournee())
                .param("motif", constat.retournee().signum() > 0 ? UUID.randomUUID() : null)
                .param("substitution", substitution ? "Farine bio" : null).param("prix", constat.prixSubstitution())
                .param("acceptee", substitution ? Boolean.TRUE : null).update();
    }
}

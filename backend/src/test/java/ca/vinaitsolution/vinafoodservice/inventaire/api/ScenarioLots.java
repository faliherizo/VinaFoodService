package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tenant d'essai des lots et du registre de congélation (VF-12) : celui de {@link ScenarioInventaire} (25 kg de farine hors lot),
 * plus un congélateur au site et un catalogue de durées de conservation désigné (« P3M », « P14D », et « LONGUE », illisible).
 */
final class ScenarioLots {

    final ScenarioInventaire inventaire;
    private final EnregistrerMouvementGestionnaire entrees;
    String congelateur;
    String durees;
    String troisMois;
    String illisible;

    ScenarioLots(MockMvc mvc, EnregistrerMouvementGestionnaire entrees) {
        this.inventaire = new ScenarioInventaire(mvc, entrees);
        this.entrees = entrees;
    }

    ScenarioLots monter(Instant le) throws Exception {
        inventaire.monter(le);
        congelateur = ScenarioInventaire.idCree(inventaire.envoyer(post("/api/v1/installations/" + inventaire.site
                + "/lieux-stockage"), "{\"code\": \"CONG-1\", \"nom\": \"Congélateur 1\"}"));
        durees = ScenarioInventaire.idCree(inventaire.envoyer(post("/api/v1/referentiels/catalogues"),
                "{\"code\": \"durees\", \"libelles\": {\"fr-CA\": \"Durées\"}}"));
        troisMois = inventaire.valeur(durees, "P3M", "2026-01-01");
        inventaire.valeur(durees, "P14D", "2026-01-01");
        illisible = inventaire.valeur(durees, "LONGUE", "2026-01-01");
        inventaire.envoyer(post("/api/v1/referentiels/designations"), "{\"role\": \"inventaire.durees-conservation\", \"catalogueId\": \""
                + durees + "\"}").andExpect(status().isNoContent());
        return this;
    }

    /** Livraison reçue en lot : quantité en kg à 2 $ le kg, péremption et numéro du fournisseur, lieu de stockage facultatif. */
    Optional<MouvementId> entreeEnLot(String quantite, LocalDate peremption, Optional<String> lieu, Instant le) {
        CaracteristiquesLot lot = new CaracteristiquesLot(Optional.of(peremption), Optional.of("L-" + peremption),
                lieu.map(UUID::fromString).map(LieuId::new));
        return entrees.traiter(new EnregistrerMouvementCommande(new LocataireId(inventaire.locataire),
                new SiteId(UUID.fromString(inventaire.site)), new EnregistrerMouvementCommande.Mouvement(
                        new DenreeId(UUID.fromString(inventaire.farine)), NatureMouvement.ENTREE, new QuantiteSaisie(
                        Optional.of(new BigDecimal(quantite)), Optional.of(new UniteId(UUID.fromString(inventaire.kg)))),
                        Optional.of(new BigDecimal("2")), Optional.of(lot)),
                new EnregistrerMouvementCommande.Provenance(new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID()),
                        new Acteur("reception-demo"), le)));
    }

    /** Surplus de production du site, écrit par le propriétaire de la base (le module production en a ses propres essais). */
    String surplus(JdbcClient proprietaire, String portions, LocalDate jour, LocalDate utiliserAuPlusTard) {
        UUID id = UUID.randomUUID();
        proprietaire.sql("INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, "
                        + "portions, utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le) VALUES (:locataire, :id, :site, :jour, "
                        + ":repas, :recette, 'Pâté chinois', :portions, :limite, :lieu, 'Chambre froide', 'chef-demo', now())")
                .param("locataire", inventaire.locataire).param("id", id)
                .param("site", UUID.fromString(inventaire.site)).param("jour", jour).param("repas", UUID.randomUUID())
                .param("recette", UUID.randomUUID()).param("portions", new BigDecimal(portions)).param("limite", utiliserAuPlusTard)
                .param("lieu", UUID.randomUUID()).update();
        return id.toString();
    }
}

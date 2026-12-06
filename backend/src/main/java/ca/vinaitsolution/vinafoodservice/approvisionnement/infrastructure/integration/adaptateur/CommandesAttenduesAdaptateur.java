package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeRechercheeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneCommandeeVue;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande envoyée qu'un avis de livraison annonce (VF-28, EF-41) : lue par numéro et fournisseur sous la RLS du tenant, avec ses
 * lignes (au plus 500), sans charger l'agrégat. Seule une commande envoyée est attendue.
 */
@Component
public class CommandesAttenduesAdaptateur implements CommandesAttendues {

    static final String COMMANDE = "SELECT id, site_id FROM approvisionnement.commande WHERE locataire_id = :locataire "
            + "AND fournisseur_id = :fournisseur AND numero = :numero AND etat = 'ENVOYEE'";
    static final String LIGNES = "SELECT code_produit, denree_nom, format, commandee FROM approvisionnement.ligne_commande "
            + "WHERE locataire_id = :locataire AND commande_id = :commande AND commandee > 0 ORDER BY denree_nom, code_produit LIMIT 500";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CommandesAttenduesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CommandeAttendueVue> commande(LocataireId locataire, CommandeRechercheeVue recherche) {
        portee.appliquer(locataire);
        List<?> trouvees = entites.createNativeQuery(COMMANDE).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", recherche.fournisseur()).setParameter("numero", recherche.numero()).getResultList();
        return trouvees.stream().findFirst().map(ligne -> attendue(locataire, recherche.numero(), (Object[]) ligne));
    }

    private CommandeAttendueVue attendue(LocataireId locataire, String numero, Object[] commande) {
        UUID id = (UUID) commande[0];
        List<?> lignes = entites.createNativeQuery(LIGNES).setParameter("locataire", locataire.valeur())
                .setParameter("commande", id).getResultList();
        return new CommandeAttendueVue(id, numero, (UUID) commande[1], lignes.stream()
                .map(ligne -> ligne((Object[]) ligne)).toList());
    }

    private static LigneCommandeeVue ligne(Object[] colonnes) {
        return new LigneCommandeeVue((String) colonnes[0], (String) colonnes[1], (String) colonnes[2], (BigDecimal) colonnes[3]);
    }
}

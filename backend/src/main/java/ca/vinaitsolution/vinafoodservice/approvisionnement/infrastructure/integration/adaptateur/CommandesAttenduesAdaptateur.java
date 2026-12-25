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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande envoyée qu'un avis de livraison annonce (VF-28, EF-41) : lue par numéro et fournisseur sous la RLS du tenant, avec ses
 * lignes (au plus 500), sans charger l'agrégat, en HQL (ADR 0189). Seule une commande envoyée est attendue.
 */
@Component
public class CommandesAttenduesAdaptateur implements CommandesAttendues {

    static final int LIGNES_MAX = 500;
    static final String COMMANDE = """
            select c.id, c.siteId from CommandeJpa c
            where c.locataireId = :locataire and c.fournisseurId = :fournisseur and c.numero = :numero and c.etat in ('ENVOYEE', 'CONFIRMEE')
            """;
    static final String LIGNES = """
            select new ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneCommandeeVue(l.codeProduit, l.denreeNom, l.format,
              l.commandee)
            from LigneCommandeJpa l where l.locataireId = :locataire and l.commandeId = :commande and l.commandee > 0
            order by l.denreeNom, l.codeProduit
            """;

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
        return entites.createQuery(COMMANDE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", recherche.fournisseur()).setParameter("numero", recherche.numero()).setMaxResults(1)
                .getResultList().stream().findFirst().map(commande -> attendue(locataire, recherche.numero(), commande));
    }

    private CommandeAttendueVue attendue(LocataireId locataire, String numero, Object[] commande) {
        UUID id = (UUID) commande[0];
        List<LigneCommandeeVue> lignes = entites.createQuery(LIGNES, LigneCommandeeVue.class).setParameter("locataire", locataire.valeur())
                .setParameter("commande", id).setMaxResults(LIGNES_MAX).getResultList();
        return new CommandeAttendueVue(id, numero, (UUID) commande[1], lignes);
    }
}

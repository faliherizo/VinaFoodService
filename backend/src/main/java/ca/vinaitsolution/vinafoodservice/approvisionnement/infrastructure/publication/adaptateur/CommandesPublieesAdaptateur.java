package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandesPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandesSitePublieesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Décompte publié des commandes par site : une requête HQL agrégée, paramétrée, sous la RLS du tenant (index
 * {@code commande_attente_ix}) ; {@code count(case when … then 1 end)} au lieu de {@code FILTER} (ADR 0189). Une commande confirmée
 * est une commande envoyée (VF-92).
 */
@Component
public class CommandesPublieesAdaptateur implements CommandesPubliees {

    static final String DECOMPTES = """
            select c.siteId, count(case when c.etat = 'A_VALIDER' then 1 end),
              count(case when c.etat in ('ENVOYEE', 'CONFIRMEE') and c.livraisonLe >= :aujourdhui then 1 end)
            from CommandeJpa c
            where c.locataireId = :locataire and c.siteId in (:sites) and c.etat in ('A_VALIDER', 'ENVOYEE', 'CONFIRMEE')
            group by c.siteId
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CommandesPublieesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public List<CommandesSitePublieesVue> decomptes(LocataireId locataire, Set<UUID> sites, LocalDate aujourdhui) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par décompte des commandes");
        }
        if (sites.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return entites.createQuery(DECOMPTES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(sites)).setParameter("aujourdhui", aujourdhui).getResultList().stream()
                .map(CommandesPublieesAdaptateur::decompte).filter(decompte -> decompte.aValider() + decompte.envoyees() > 0).toList();
    }

    private static CommandesSitePublieesVue decompte(Object[] colonnes) {
        return new CommandesSitePublieesVue((UUID) colonnes[0], ((Number) colonnes[1]).longValue(), ((Number) colonnes[2]).longValue());
    }
}

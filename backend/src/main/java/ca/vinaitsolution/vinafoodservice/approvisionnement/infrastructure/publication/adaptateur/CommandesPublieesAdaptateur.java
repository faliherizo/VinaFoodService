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

/** Décompte publié des commandes par site : une requête agrégée, paramétrée, sous la RLS du tenant (index {@code commande_attente_ix}). */
@Component
public class CommandesPublieesAdaptateur implements CommandesPubliees {

    static final String DECOMPTES = "SELECT site_id, count(*) FILTER (WHERE etat = 'A_VALIDER'), "
            + "count(*) FILTER (WHERE etat = 'ENVOYEE' AND livraison_le >= :aujourdhui) FROM approvisionnement.commande "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND etat IN ('A_VALIDER', 'ENVOYEE') GROUP BY site_id";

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
        List<?> lignes = entites.createNativeQuery(DECOMPTES).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(sites)).setParameter("aujourdhui", aujourdhui).getResultList();
        return lignes.stream().map(CommandesPublieesAdaptateur::decompte)
                .filter(decompte -> decompte.aValider() + decompte.envoyees() > 0).toList();
    }

    private static CommandesSitePublieesVue decompte(Object ligne) {
        Object[] colonnes = (Object[]) ligne;
        return new CommandesSitePublieesVue((UUID) colonnes[0], ((Number) colonnes[1]).longValue(), ((Number) colonnes[2]).longValue());
    }
}

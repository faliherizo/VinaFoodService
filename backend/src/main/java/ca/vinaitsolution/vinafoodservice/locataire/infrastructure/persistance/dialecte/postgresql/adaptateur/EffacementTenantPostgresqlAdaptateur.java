package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Destruction par la seule fonction {@code locataire.detruire_tenant} (ADR 0017), en portée plateforme. Propre à PostgreSQL (ADR 0189,
 * lot 5) : la fonction parcourt le catalogue de la base pour atteindre toute table portant un tenant, y compris celles d'un module que
 * ce code ignore, et s'exécute avec les droits de son propriétaire, seuls à permettre la suppression. HQL ne sait dire ni l'un ni
 * l'autre. {@code @Repository} garde la traduction des erreurs de la base en {@code DataAccessException}.
 */
@Repository
@DialectePostgresql
public class EffacementTenantPostgresqlAdaptateur implements EffacementTenant {

    private static final TypeReference<Map<String, Long>> DECOMPTE = new TypeReference<>() {
    };

    private final EntityManager entites;
    private final PorteePlateforme portee;
    private final JsonMapper json;

    public EffacementTenantPostgresqlAdaptateur(EntityManager entites, PorteePlateforme portee, JsonMapper json) {
        this.entites = entites;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional
    public Map<String, Long> effacer(LocataireId locataire) {
        portee.appliquer();
        Object decompte = entites.createNativeQuery("SELECT CAST(locataire.detruire_tenant(:locataire) AS text)")
                .setParameter("locataire", locataire.valeur()).getSingleResult();
        // La base a supprimé des lignes que la session peut encore tenir : rien de ce qui suit ne doit les relire ni les réécrire.
        entites.clear();
        return json.readValue(decompte.toString(), DECOMPTE);
    }
}

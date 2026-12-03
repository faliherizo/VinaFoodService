package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/** Destruction par la seule fonction {@code locataire.detruire_tenant} (ADR 0017), en portée plateforme. */
@Repository
public class EffacementTenantAdaptateur implements EffacementTenant {

    private static final TypeReference<Map<String, Long>> DECOMPTE = new TypeReference<>() {
    };

    private final EntityManager entites;
    private final PorteePlateforme portee;
    private final JsonMapper json;

    public EffacementTenantAdaptateur(EntityManager entites, PorteePlateforme portee, JsonMapper json) {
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
        return json.readValue(decompte.toString(), DECOMPTE);
    }
}

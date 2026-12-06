package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ControlePrixSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de demande : insertion ou incrément atomique de la ligne (tenant, nature, année), qui sérialise deux préparations
 * simultanées. Le rang est pris dans la transaction de la préparation : une préparation refusée ensuite ne consomme aucun rang.
 */
@Repository
public class NumerosDemandeRepositoryAdaptateur implements NumerosDemandeRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public NumerosDemandeRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int prochain(LocataireId locataire, NatureAjustement nature, int annee) {
        portee.appliquer(locataire);
        return ((Number) entites.createNativeQuery(ControlePrixSql.PROCHAIN_NUMERO_DEMANDE).setParameter("locataire", locataire.valeur())
                .setParameter("nature", nature.name()).setParameter("annee", annee).getSingleResult()).intValue();
    }
}

package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de demande, une ligne par tenant, nature et année, en HQL (ADR 0189 : {@code RETURNING} n'y existe pas). La
 * ligne est avancée par une mise à jour, qui en prend le verrou jusqu'à la fin de la transaction : une seconde préparation attend, puis
 * avance le compteur validé. Le premier numéro de l'année crée la ligne ; deux créations simultanées se départagent sur la clé primaire,
 * la seconde attend la première puis avance la ligne créée (ou la crée elle-même si la première est annulée). Le rang est relu dans la
 * transaction qui l'a réservé, celle de la préparation : une préparation refusée ensuite ne consomme aucun rang.
 */
@Repository
public class NumerosDemandeRepositoryAdaptateur implements NumerosDemandeRepository {

    private static final String AVANCER = """
            update CompteurDemandeJpa c set c.dernier = c.dernier + 1
            where c.locataireId = :locataire and c.nature = :nature and c.annee = :annee""";
    private static final String CREER = """
            insert into CompteurDemandeJpa (locataireId, nature, annee, dernier) values (:locataire, :nature, :annee, 1)
            on conflict (locataireId, nature, annee) do nothing""";
    private static final String DERNIER = """
            select c.dernier from CompteurDemandeJpa c where c.locataireId = :locataire and c.nature = :nature and c.annee = :annee""";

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
        if (ecrire(AVANCER, locataire, nature, annee) == 0) {
            if (ecrire(CREER, locataire, nature, annee) == 1) {
                return 1;
            }
            ecrire(AVANCER, locataire, nature, annee);
        }
        return entites.createQuery(DERNIER, Integer.class).setParameter("locataire", locataire.valeur())
                .setParameter("nature", nature.name()).setParameter("annee", annee).getSingleResult();
    }

    private int ecrire(String requete, LocataireId locataire, NatureAjustement nature, int annee) {
        return entites.createQuery(requete).setParameter("locataire", locataire.valeur()).setParameter("nature", nature.name())
                .setParameter("annee", annee).executeUpdate();
    }
}

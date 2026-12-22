package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compteur des numéros de commande, une ligne par tenant et par année, en HQL (ADR 0189 : {@code RETURNING} n'y existe pas). La ligne
 * est avancée par une mise à jour, qui en prend le verrou jusqu'à la fin de la transaction : une seconde préparation attend, puis avance
 * le compteur validé. Le premier numéro de l'année crée la ligne ; deux créations simultanées se départagent sur la clé primaire, la
 * seconde attend la première puis avance la ligne créée (ou la crée elle-même si la première est annulée). Le rang est relu dans la
 * transaction qui l'a réservé : jamais un doublon. Une réservation annulée avec sa transaction rend son rang ; mais la préparation n'en
 * ouvre pas : le rang est validé seul, et une préparation qui échoue ensuite laisse un trou (admis, comme avant VF-71).
 */
@Repository
public class NumerosCommandeRepositoryAdaptateur implements NumerosCommandeRepository {

    private static final String AVANCER = """
            update CompteurCommandeJpa c set c.dernier = c.dernier + 1 where c.locataireId = :locataire and c.annee = :annee
            """;
    private static final String CREER = """
            insert into CompteurCommandeJpa (locataireId, annee, dernier) values (:locataire, :annee, 1)
            on conflict (locataireId, annee) do nothing
            """;
    private static final String DERNIER = """
            select c.dernier from CompteurCommandeJpa c where c.locataireId = :locataire and c.annee = :annee
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public NumerosCommandeRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int prochain(LocataireId locataire, int annee) {
        portee.appliquer(locataire);
        if (ecrire(AVANCER, locataire, annee) == 0) {
            if (ecrire(CREER, locataire, annee) == 1) {
                return 1;
            }
            ecrire(AVANCER, locataire, annee);
        }
        return entites.createQuery(DERNIER, Integer.class).setParameter("locataire", locataire.valeur()).setParameter("annee", annee)
                .getSingleResult();
    }

    private int ecrire(String requete, LocataireId locataire, int annee) {
        return entites.createQuery(requete).setParameter("locataire", locataire.valeur()).setParameter("annee", annee).executeUpdate();
    }
}

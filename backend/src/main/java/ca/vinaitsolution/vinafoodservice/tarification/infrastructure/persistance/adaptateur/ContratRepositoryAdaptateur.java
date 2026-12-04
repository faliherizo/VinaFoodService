package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ContratDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixConvenuDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.SiteContratDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ContratJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur.ContratPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Contrats en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. Les sites et les prix convenus sont en ajout seul ;
 * la mise à jour, conditionnelle (ADR 0040), relit le contrat verrouillé et n'insère que les prix convenus qui suivent ceux déjà
 * enregistrés. Un numéro déjà pris (contrainte {@value #NUMERO_UNIQUE}) devient {@link NumeroContratDejaUtilise}.
 */
@Repository
public class ContratRepositoryAdaptateur implements ContratRepository {

    static final String NUMERO_UNIQUE = "contrat_numero_uk";

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts du contrat, de ses sites et de ses prix convenus. */
    public record Depots(ContratDepot contrats, SiteContratDepot sites, PrixConvenuDepot prixConvenus) {
    }

    public ContratRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Contrat contrat) {
        portee.appliquer(contrat.entete().locataire());
        try {
            entites.persist(ContratPersistanceMappeur.enregistrement(contrat));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw traduire(erreur);
        }
        ContratPersistanceMappeur.sites(contrat).forEach(entites::persist);
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Contrat> charger(LocataireId locataire, ContratId contrat) {
        portee.appliquer(locataire);
        return depots.contrats().findByLocataireIdAndId(locataire.valeur(), contrat.valeur()).map(this::reconstituer);
    }

    @Override
    @Transactional
    public void mettreAJour(Contrat contrat, VersionAgregat versionLue) {
        portee.appliquer(contrat.entete().locataire());
        ContratJpa courant = depots.contrats().findByLocataireIdAndId(contrat.entete().locataire().valeur(),
                contrat.entete().id().valeur()).orElseThrow(ContratIntrouvable::new);
        entites.refresh(courant, LockModeType.PESSIMISTIC_WRITE);
        if (courant.suivi().version() != versionLue.numero()) {
            throw reconstituer(courant).revision().concurrente();
        }
        int enregistres = depots.prixConvenus().findByLocataireIdAndContratIdOrderByRang(courant.locataireId(), courant.id()).size();
        IntStream.rangeClosed(enregistres + 1, contrat.prixConvenus().size())
                .forEach(rang -> entites.persist(ContratPersistanceMappeur.prixConvenu(contrat, rang)));
        courant.suivre(ContratPersistanceMappeur.suivi(contrat));
        entites.flush();
    }

    private Contrat reconstituer(ContratJpa contrat) {
        return ContratPersistanceMappeur.contrat(contrat,
                depots.sites().findByLocataireIdAndContratIdInOrderBySiteId(contrat.locataireId(), List.of(contrat.id())),
                depots.prixConvenus().findByLocataireIdAndContratIdOrderByRang(contrat.locataireId(), contrat.id()));
    }

    /** Seule contrainte d'unicité de l'en-tête du contrat : son numéro dans le tenant ({@value #NUMERO_UNIQUE}). */
    static RuntimeException traduire(RuntimeException erreur) {
        return ViolationUnicite.estEnCause(erreur) ? new NumeroContratDejaUtilise() : erreur;
    }
}

package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceEnConflit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondancesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ConnecteurComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.CorrespondanceComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur.EchangesComptablesPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Connecteur financier, santé, planification et correspondances en JPA (VF-27, ADR 0009), dans la portée du tenant. Le réglage est
 * relu sous verrou de ligne avant d'être remplacé sur la version lue ; la réservation des chargements saute le connecteur qu'une autre
 * instance tient déjà ({@link ReservationFile}). Une correspondance est unique par code et par objet interne, dans chaque nature.
 */
@Repository
public class ConnecteurComptablePersistanceAdaptateur implements ConnecteurComptableRepository, CorrespondanceRepository {

    /** Le connecteur actif du tenant, sauté si une autre instance le tient ({@link ReservationFile}). */
    static final String RESERVER = """
            select c from ConnecteurComptableJpa c where c.locataireId = :locataire and c.actif = true""";
    private static final String CORRESPONDANCES = """
            select c from CorrespondanceComptableJpa c where c.locataireId = :locataire order by c.type, c.code""";
    private static final String NOMBRE = "select count(c) from CorrespondanceComptableJpa c where c.locataireId = :locataire";
    private static final String AUTRE_CODE = """
            select count(c) from CorrespondanceComptableJpa c where c.locataireId = :locataire and c.type = :type
              and c.interneId = :interne and c.code <> :code""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ConnecteurComptablePersistanceAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConnecteurComptable> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ConnecteurComptableJpa.class, locataire.valeur()))
                .map(EchangesComptablesPersistanceMappeur::connecteur);
    }

    @Override
    @Transactional
    public void enregistrer(ConnecteurComptable connecteur, VersionAgregat versionLue) {
        portee.appliquer(connecteur.locataire());
        ConnecteurComptableJpa courant = entites.find(ConnecteurComptableJpa.class, connecteur.locataire().valeur(),
                LockModeType.PESSIMISTIC_WRITE);
        ConnecteurComptableJpa.Reglage reglage = EchangesComptablesPersistanceMappeur.reglage(connecteur.parametres());
        ConnecteurComptableJpa.Revision revision = EchangesComptablesPersistanceMappeur.revision(connecteur.revision());
        if (courant == null && versionLue.numero() == 0) {
            entites.persist(new ConnecteurComptableJpa(connecteur.locataire().valeur(), reglage, revision));
        } else {
            ConnecteurComptableJpa.Revision lue = Optional.ofNullable(courant).map(ConnecteurComptableJpa::revision)
                    .orElseThrow(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
            if (lue.version() != versionLue.numero()) {
                throw new ModificationConcurrente(Optional.of(lue.par()), lue.le());
            }
            courant.regler(reglage, revision);
        }
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public SanteConnecteur sante(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ConnecteurComptableJpa.class, locataire.valeur()))
                .map(jpa -> EchangesComptablesPersistanceMappeur.sante(jpa.sante())).orElse(SanteConnecteur.NEUVE);
    }

    @Override
    @Transactional
    public void noterSante(LocataireId locataire, SanteConnecteur sante) {
        portee.appliquer(locataire);
        Optional.ofNullable(entites.find(ConnecteurComptableJpa.class, locataire.valeur()))
                .ifPresent(jpa -> jpa.noter(EchangesComptablesPersistanceMappeur.sante(sante)));
        entites.flush();
    }

    @Override
    @Transactional
    public List<TypeChargement> reserverChargements(LocataireId locataire, Instant maintenant, Duration bail) {
        portee.appliquer(locataire);
        List<ConnecteurComptableJpa> tenus = entites.createQuery(RESERVER, ConnecteurComptableJpa.class)
                .setParameter("locataire", locataire.valeur()).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint(ReservationFile.DELAI_VERROU, ReservationFile.SAUTER_TENUES).getResultList();
        if (tenus.isEmpty()) {
            return List.of();
        }
        ConnecteurComptableJpa jpa = tenus.getFirst();
        ConnecteurComptable connecteur = EchangesComptablesPersistanceMappeur.connecteur(jpa);
        List<TypeChargement> dus = Arrays.stream(TypeChargement.values()).filter(type -> connecteur.assure(type.capacite())
                && connecteur.parametres().cadences().de(type).heures() > 0
                && prochain(jpa.prochains(), type).map(prevu -> !prevu.isAfter(maintenant)).orElse(true)).toList();
        dus.forEach(type -> jpa.programmer(avec(jpa.prochains(), type, maintenant.plus(bail))));
        entites.flush();
        return dus;
    }

    @Override
    @Transactional
    public void programmerChargement(LocataireId locataire, TypeChargement type, Optional<Instant> prochain) {
        portee.appliquer(locataire);
        Optional.ofNullable(entites.find(ConnecteurComptableJpa.class, locataire.valeur()))
                .ifPresent(jpa -> jpa.programmer(avec(jpa.prochains(), type, prochain.orElse(null))));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public TableCorrespondances table(LocataireId locataire) {
        portee.appliquer(locataire);
        return new TableCorrespondances(entites.createQuery(CORRESPONDANCES, CorrespondanceComptableJpa.class)
                .setParameter("locataire", locataire.valeur()).setMaxResults(TableCorrespondances.MAXIMUM).getResultList().stream()
                .map(jpa -> new Correspondance(TypeCorrespondance.valueOf(jpa.type()), new CodeExterne(jpa.code()), jpa.interneId()))
                .toList());
    }

    @Override
    @Transactional
    public void definir(LocataireId locataire, Correspondance correspondance) {
        portee.appliquer(locataire);
        long autres = entites.createQuery(AUTRE_CODE, Long.class).setParameter("locataire", locataire.valeur())
                .setParameter("type", correspondance.type().name()).setParameter("interne", correspondance.interne())
                .setParameter("code", correspondance.code().valeur()).getSingleResult();
        if (autres > 0) {
            throw new CorrespondanceEnConflit();
        }
        CorrespondanceComptableJpa.Cle cle = cle(locataire, correspondance.type(), correspondance.code());
        CorrespondanceComptableJpa courante = entites.find(CorrespondanceComptableJpa.class, cle);
        if (courante != null) {
            courante.designer(correspondance.interne());
        } else if (entites.createQuery(NOMBRE, Long.class).setParameter("locataire", locataire.valeur()).getSingleResult()
                >= TableCorrespondances.MAXIMUM) {
            throw new CorrespondancesTropNombreuses();
        } else {
            entites.persist(new CorrespondanceComptableJpa(cle, correspondance.interne()));
        }
        entites.flush();
    }

    @Override
    @Transactional
    public boolean retirer(LocataireId locataire, TypeCorrespondance type, CodeExterne code) {
        portee.appliquer(locataire);
        CorrespondanceComptableJpa courante = entites.find(CorrespondanceComptableJpa.class, cle(locataire, type, code));
        if (courante == null) {
            return false;
        }
        entites.remove(courante);
        entites.flush();
        return true;
    }

    private static CorrespondanceComptableJpa.Cle cle(LocataireId locataire, TypeCorrespondance type, CodeExterne code) {
        return new CorrespondanceComptableJpa.Cle(locataire.valeur(), type.name(), code.valeur());
    }

    static Optional<Instant> prochain(ConnecteurComptableJpa.Prochains prochains, TypeChargement type) {
        return Optional.ofNullable(switch (type) {
            case BUDGETS -> prochains.budgets();
            case FACTURES -> prochains.factures();
            case PAIEMENTS -> prochains.paiements();
        });
    }

    static ConnecteurComptableJpa.Prochains avec(ConnecteurComptableJpa.Prochains prochains, TypeChargement type, Instant prochain) {
        return switch (type) {
            case BUDGETS -> new ConnecteurComptableJpa.Prochains(prochain, prochains.factures(), prochains.paiements());
            case FACTURES -> new ConnecteurComptableJpa.Prochains(prochains.budgets(), prochain, prochains.paiements());
            case PAIEMENTS -> new ConnecteurComptableJpa.Prochains(prochains.budgets(), prochains.factures(), prochain);
        };
    }
}

package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ChargementComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EnvoiComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LigneRejeteeComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur.EchangesComptablesPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Boîte d'envoi comptable et journal des chargements en JPA (VF-27, ADR 0009), dans la portée du tenant. Programmer un fait déjà
 * programmé ne fait rien ({@code on conflict do nothing} en HQL) : la transaction de l'appelant n'est jamais interrompue. La réservation des
 * envois dus saute ceux qu'une autre instance tient ({@link ReservationFile}). Un chargement et ses lignes rejetées s'écrivent
 * ensemble.
 */
@Repository
public class EchangesComptablesPersistanceAdaptateur implements EnvoiComptableRepository, ChargementComptableRepository {

    static final String PROGRAMMER = """
            insert into EnvoiComptableJpa (locataireId, id, type, faitId, reference, siteId, fournisseurId, dateEffet, montant, devise,
                                           etat, essais, prochainEssai, programmeLe)
            values (:locataire, :id, :type, :fait, :reference, :site, :fournisseur, :date, :montant, :devise, :etat, 0, :prochain,
                    :programme)
            on conflict (locataireId, type, faitId) do nothing""";
    /** Une seule racine verrouillée ; les lignes qu'une autre instance tient sont sautées ({@link ReservationFile}). */
    static final String DUS = """
            select e from EnvoiComptableJpa e where e.locataireId = :locataire and e.etat = 'EN_ATTENTE' and e.prochainEssai <= :maintenant
            order by e.prochainEssai, e.id""";
    private static final String DERNIER_REUSSI = """
            select max(c.fin) from ChargementComptableJpa c where c.locataireId = :locataire and c.echec is null""";
    private static final String DERNIER_ECHOUE = """
            select max(c.fin) from ChargementComptableJpa c where c.locataireId = :locataire and c.echec is not null""";
    private static final String DERNIER_SUCCES = """
            select max(c.debut) from ChargementComptableJpa c where c.locataireId = :locataire and c.type = :type and c.echec is null""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public EchangesComptablesPersistanceAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public boolean programmer(EnvoiComptable envoi) {
        portee.appliquer(envoi.locataire());
        EnvoiComptable.Objet objet = envoi.objet();
        return entites.createQuery(PROGRAMMER).setParameter("locataire", envoi.locataire().valeur())
                .setParameter("id", envoi.id().valeur()).setParameter("type", objet.type().name()).setParameter("fait", objet.fait())
                .setParameter("reference", objet.reference()).setParameter("site", objet.contenu().site())
                .setParameter("fournisseur", objet.contenu().fournisseur()).setParameter("date", objet.contenu().date())
                .setParameter("montant", objet.contenu().montant()).setParameter("devise", objet.contenu().devise())
                .setParameter("etat", envoi.suivi().etat().name()).setParameter("prochain", envoi.suivi().prochainEssai().orElseThrow())
                .setParameter("programme", envoi.suivi().programmeLe()).executeUpdate() == 1;
    }

    @Override
    @Transactional
    public List<EnvoiComptable> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        portee.appliquer(locataire);
        List<EnvoiComptableJpa> dus = entites.createQuery(DUS, EnvoiComptableJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("maintenant", maintenant).setMaxResults(limite).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint(ReservationFile.DELAI_VERROU, ReservationFile.SAUTER_TENUES).getResultList();
        dus.forEach(du -> du.suivre(new EnvoiComptableJpa.Suivi(du.suivi().etat(), du.suivi().essais(), maintenant.plus(bail),
                du.suivi().dernierCode(), du.suivi().envoyeLe())));
        entites.flush();
        return dus.stream().map(EchangesComptablesPersistanceMappeur::envoi).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EnvoiComptable> charger(LocataireId locataire, EnvoiComptableId envoi) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(EnvoiComptableJpa.class, new EnvoiComptableJpa.Cle(locataire.valeur(), envoi.valeur())))
                .map(EchangesComptablesPersistanceMappeur::envoi);
    }

    @Override
    @Transactional
    public void enregistrer(EnvoiComptable envoi) {
        portee.appliquer(envoi.locataire());
        entites.find(EnvoiComptableJpa.class, new EnvoiComptableJpa.Cle(envoi.locataire().valeur(), envoi.id().valeur()))
                .suivre(EchangesComptablesPersistanceMappeur.suivi(envoi.suivi()));
        entites.flush();
    }

    @Override
    @Transactional
    public void consigner(ChargementComptable chargement) {
        portee.appliquer(chargement.locataire());
        ChargementComptable.Deroulement deroulement = chargement.deroulement();
        ChargementComptableJpa.Cle cle = new ChargementComptableJpa.Cle(chargement.locataire().valeur(), chargement.id().valeur());
        entites.persist(new ChargementComptableJpa(cle, new ChargementComptableJpa.Deroulement(deroulement.type().name(),
                deroulement.declenchement().name(), deroulement.debut(), deroulement.fin(), chargement.echec().orElse(null),
                deroulement.complet()),
                new ChargementComptableJpa.Compteurs(chargement.bilan().lues(), chargement.bilan().importees(),
                        chargement.bilan().dejaPresentes(), chargement.bilan().rejetees().size())));
        entites.flush();
        for (LigneRejetee ligne : chargement.bilan().rejetees()) {
            entites.persist(new LigneRejeteeComptableJpa(new LigneRejeteeComptableJpa.Cle(cle.locataireId(), cle.id(), ligne.rang()),
                    ligne.reference().orElse(null), ligne.motif()));
        }
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public FraicheurComptable fraicheur(LocataireId locataire) {
        portee.appliquer(locataire);
        return new FraicheurComptable(dernier(locataire, DERNIER_REUSSI), dernier(locataire, DERNIER_ECHOUE));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> dernierSucces(LocataireId locataire, TypeChargement type) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.createQuery(DERNIER_SUCCES, Instant.class).setParameter("locataire", locataire.valeur())
                .setParameter("type", type.name()).getSingleResult());
    }

    private Optional<Instant> dernier(LocataireId locataire, String requete) {
        return Optional.ofNullable(entites.createQuery(requete, Instant.class).setParameter("locataire", locataire.valeur())
                .getSingleResult());
    }
}

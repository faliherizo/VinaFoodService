package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ConnecteurJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.HotesAutorisesJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.SanteConnecteurJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur.EchangesPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Connecteurs, santé et hôtes autorisés en JPA (ADR 0009), dans la portée du tenant. Le réglage est relu sous verrou de ligne avant
 * d'être remplacé sur la version lue ; la réservation des tirages saute les connecteurs qu'une autre instance tient déjà
 * ({@link ReservationFile}). Le tableau de bord se lit en trois requêtes par page.
 */
@Repository
public class ConnecteursPersistanceAdaptateur implements ConnecteurRepository, ListeHotesAutorisesRepository, ConnecteurLecture {

    /**
     * Tirages de prix dus : connecteur actif, planifié, sans santé ou dont le prochain tirage est passé. La santé est lue par un
     * {@code not exists} et non par une jointure : seule la ligne du connecteur est verrouillée ({@link ReservationFile}).
     */
    static final String TIRAGES_DUS = """
            select c from ConnecteurJpa c
            where c.locataireId = :locataire and c.actif = true and c.frequenceHeures > 0 and c.capacites like '%PRIX%'
              and not exists (select 1 from SanteConnecteurJpa s where s.locataireId = c.locataireId and s.fournisseurId = c.fournisseurId
                and s.prochainTirage > :maintenant)
            order by c.fournisseurId""";
    private static final String CONNECTEURS = """
            select c from ConnecteurJpa c where c.locataireId = :locataire order by c.modifieLe desc, c.fournisseurId""";
    private static final String NOMBRE = "select count(c) from ConnecteurJpa c where c.locataireId = :locataire";
    private static final String SANTES = """
            select s from SanteConnecteurJpa s where s.locataireId = :locataire and s.fournisseurId in :fournisseurs""";
    private static final String QUARANTAINES = """
            select e.fournisseurId, e.quarantaine from EchangeJpa e where e.locataireId = :locataire and e.fournisseurId in :fournisseurs
              and e.type = 'PRIX' and e.resultat = 'SUCCES' and e.le = (select max(d.le) from EchangeJpa d where d.locataireId = e.locataireId
              and d.fournisseurId = e.fournisseurId and d.type = 'PRIX' and d.resultat = 'SUCCES')""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ConnecteursPersistanceAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Connecteur> charger(LocataireId locataire, FournisseurId fournisseur) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ConnecteurJpa.class, cle(locataire, fournisseur))).map(EchangesPersistanceMappeur::connecteur);
    }

    @Override
    @Transactional
    public void enregistrer(Connecteur connecteur, VersionAgregat versionLue) {
        portee.appliquer(connecteur.locataire());
        ConnecteurJpa.Cle cle = cle(connecteur.locataire(), connecteur.fournisseur());
        ConnecteurJpa courant = entites.find(ConnecteurJpa.class, cle, LockModeType.PESSIMISTIC_WRITE);
        ConnecteurJpa.Revision revision = EchangesPersistanceMappeur.revision(connecteur.revision());
        ConnecteurJpa.Reglage reglage = EchangesPersistanceMappeur.reglage(connecteur.parametres());
        if (courant == null && versionLue.numero() == 0) {
            entites.persist(new ConnecteurJpa(cle, reglage, revision));
        } else {
            exigerVersion(Optional.ofNullable(courant).map(ConnecteurJpa::revision), versionLue);
            courant.regler(reglage, revision);
        }
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public SanteConnecteur sante(LocataireId locataire, FournisseurId fournisseur) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(SanteConnecteurJpa.class, cle(locataire, fournisseur)))
                .map(sante -> EchangesPersistanceMappeur.sante(sante.etat())).orElse(SanteConnecteur.NEUVE);
    }

    @Override
    @Transactional
    public void noterSante(LocataireId locataire, FournisseurId fournisseur, SanteConnecteur sante) {
        portee.appliquer(locataire);
        noter(cle(locataire, fournisseur), EchangesPersistanceMappeur.sante(sante));
        entites.flush();
    }

    @Override
    @Transactional
    public List<Connecteur> reserverTirages(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        portee.appliquer(locataire);
        List<ConnecteurJpa> dus = entites.createQuery(TIRAGES_DUS, ConnecteurJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("maintenant", maintenant).setMaxResults(limite).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint(ReservationFile.DELAI_VERROU, ReservationFile.SAUTER_TENUES).getResultList();
        dus.forEach(du -> {
            SanteConnecteurJpa existante = entites.find(SanteConnecteurJpa.class, du.cle());
            SanteConnecteur sante = existante == null ? SanteConnecteur.NEUVE : EchangesPersistanceMappeur.sante(existante.etat());
            noter(du.cle(), EchangesPersistanceMappeur.sante(sante.programmer(Optional.of(maintenant.plus(bail)))));
        });
        entites.flush();
        return dus.stream().map(EchangesPersistanceMappeur::connecteur).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ListeHotesAutorises charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(HotesAutorisesJpa.class, locataire.valeur())).map(jpa -> new ListeHotesAutorises(locataire,
                new HotesAutorises(jpa.hotes().isEmpty() ? Set.of() : new HashSet<>(Arrays.asList(jpa.hotes().split(" ")))),
                EchangesPersistanceMappeur.revisionDomaine(jpa.revision()))).orElseGet(() -> ListeHotesAutorises.vide(locataire));
    }

    @Override
    @Transactional
    public void enregistrer(ListeHotesAutorises liste, VersionAgregat versionLue) {
        portee.appliquer(liste.locataire());
        HotesAutorisesJpa courant = entites.find(HotesAutorisesJpa.class, liste.locataire().valeur(), LockModeType.PESSIMISTIC_WRITE);
        String hotes = liste.hotes().motifs().stream().sorted().collect(Collectors.joining(" "));
        ConnecteurJpa.Revision revision = EchangesPersistanceMappeur.revision(liste.revision());
        if (courant == null && versionLue.numero() == 0) {
            entites.persist(new HotesAutorisesJpa(liste.locataire().valeur(), hotes, revision));
        } else {
            exigerVersion(Optional.ofNullable(courant).map(HotesAutorisesJpa::revision), versionLue);
            courant.remplacer(hotes, revision);
        }
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConnecteurVue> connecteurs(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        List<ConnecteurJpa> page = entites.createQuery(CONNECTEURS, ConnecteurJpa.class).setParameter("locataire", locataire.valeur())
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = entites.createQuery(NOMBRE, Long.class).setParameter("locataire", locataire.valeur()).getSingleResult();
        return new Page<>(vues(locataire, page), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConnecteurVue> connecteur(LocataireId locataire, FournisseurId fournisseur) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ConnecteurJpa.class, cle(locataire, fournisseur)))
                .map(jpa -> vues(locataire, List.of(jpa)).getFirst());
    }

    private List<ConnecteurVue> vues(LocataireId locataire, List<ConnecteurJpa> connecteurs) {
        if (connecteurs.isEmpty()) {
            return List.of();
        }
        List<UUID> fournisseurs = connecteurs.stream().map(jpa -> jpa.cle().fournisseurId()).toList();
        Map<UUID, SanteConnecteur> santes = entites.createQuery(SANTES, SanteConnecteurJpa.class).setParameter("locataire",
                locataire.valeur()).setParameter("fournisseurs", fournisseurs).getResultList().stream().collect(Collectors.toMap(
                SanteConnecteurJpa::fournisseurId, sante -> EchangesPersistanceMappeur.sante(sante.etat())));
        Map<UUID, Integer> quarantaines = entites.createQuery(QUARANTAINES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseurs", fournisseurs).getResultList().stream().collect(Collectors.toMap(
                ligne -> (UUID) ligne[0], ligne -> (Integer) ligne[1], Math::max));
        return connecteurs.stream().map(jpa -> vue(jpa, santes.getOrDefault(jpa.cle().fournisseurId(), SanteConnecteur.NEUVE),
                quarantaines.getOrDefault(jpa.cle().fournisseurId(), 0))).toList();
    }

    private static ConnecteurVue vue(ConnecteurJpa jpa, SanteConnecteur sante, int quarantaine) {
        ConnecteurJpa.Reglage reglage = jpa.reglage();
        return new ConnecteurVue(jpa.cle().fournisseurId(), new ConnecteurVue.Reglage(reglage.protocole(),
                Optional.ofNullable(reglage.adresse()), Optional.ofNullable(reglage.secretReference()),
                Arrays.asList(reglage.capacites().split(",")), reglage.frequenceHeures(), reglage.actif()),
                new ConnecteurVue.Sante(sante.dernierSucces(), sante.dernierEchec().map(SanteConnecteur.Echec::le),
                        sante.dernierEchec().map(SanteConnecteur.Echec::code), sante.echecsConsecutifs(), sante.ouvertJusqua(),
                        sante.prochainTirage(), quarantaine), jpa.revision().version());
    }

    private void noter(ConnecteurJpa.Cle cle, SanteConnecteurJpa.Etat etat) {
        SanteConnecteurJpa existante = entites.find(SanteConnecteurJpa.class, cle);
        if (existante == null) {
            entites.persist(new SanteConnecteurJpa(cle, etat));
        } else {
            existante.noter(etat);
        }
    }

    /** @throws ModificationConcurrente si rien n'existe à cette version, ou si la version courante en diffère */
    private static void exigerVersion(Optional<ConnecteurJpa.Revision> courante, VersionAgregat versionLue) {
        ConnecteurJpa.Revision revision = courante.orElseThrow(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
        if (revision.version() != versionLue.numero()) {
            throw new ModificationConcurrente(Optional.of(revision.par()), revision.le());
        }
    }

    private static ConnecteurJpa.Cle cle(LocataireId locataire, FournisseurId fournisseur) {
        return new ConnecteurJpa.Cle(locataire.valeur(), fournisseur.valeur());
    }
}

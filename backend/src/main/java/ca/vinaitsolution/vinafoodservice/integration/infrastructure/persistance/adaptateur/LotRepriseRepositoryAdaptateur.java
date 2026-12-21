package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ErreurLigneLotJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.FichierLotJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LigneLotJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LotRepriseJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Lots de reprise en JPA (ADR 0009), dans la portée du tenant. Le lot à appliquer est relu sous verrou de ligne
 * ({@code SELECT … FOR UPDATE}) : deux applications du même lot se succèdent, la seconde voit la version de la première. À chaque
 * application, le statut et la clé des lignes changent et leurs erreurs sont remplacées. Chaque table est écrite après celle
 * qu'elle référence.
 */
@Repository
public class LotRepriseRepositoryAdaptateur implements LotRepriseRepository {

    private static final String NUMERO_MAXIMAL = "select coalesce(max(l.numero), 0) from LotRepriseJpa l where l.locataireId = :locataire";
    private static final String LIGNES = """
            select l from LigneLotJpa l where l.locataireId = :locataire and l.lotId = :lot order by l.numero
            """;
    private static final String ERREURS = """
            select e from ErreurLigneLotJpa e where e.locataireId = :locataire and e.lotId = :lot order by e.numero, e.rang
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final VerrouTransactionnel verrou;

    public LotRepriseRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee, VerrouTransactionnel verrou) {
        this.entites = entites;
        this.portee = portee;
        this.verrou = verrou;
    }

    /**
     * Le numéro est lu sous un verrou applicatif de transaction propre au tenant ({@link VerrouTransactionnel}), tenu jusqu'à la
     * fin de la transaction de l'appelant : un second dépôt simultané attend que le premier ait validé son lot, puis lit le maximum
     * suivant (la transaction est en {@code READ COMMITTED}). Sans ce verrou, deux dépôts lisaient le même maximum et le second
     * heurtait {@code lot_reprise_numero_uk} (500). Le verrou ne protège donc que si la lecture et l'ajout partagent une transaction.
     */
    @Override
    @Transactional
    public int prochainNumero(LocataireId locataire) {
        portee.appliquer(locataire);
        verrou.prendre(CleVerrou.duTenant("integration.lot_reprise", locataire));
        return Math.addExact(entites.createQuery(NUMERO_MAXIMAL, Integer.class).setParameter("locataire", locataire.valeur())
                .getSingleResult(), 1);
    }

    @Override
    @Transactional
    public void ajouter(LotReprise lot) {
        portee.appliquer(lot.locataire());
        LotRepriseJpa.Cle cle = new LotRepriseJpa.Cle(lot.locataire().valeur(), lot.id().valeur());
        entites.persist(new LotRepriseJpa(cle, new LotRepriseJpa.Demande(lot.identite().numero(), lot.contenu().type().code(),
                lot.contenu().activer(), lot.contenu().dateOuverture().orElse(null)), trace(lot.depot()), etat(lot)));
        entites.flush();
        entites.persist(new FichierLotJpa(new FichierLotJpa.Cle(cle.locataireId(), cle.id()), lot.contenu().fichier()));
        lot.verdicts().forEach(verdict -> entites.persist(new LigneLotJpa(new LigneLotJpa.Cle(cle.locataireId(), cle.id(),
                verdict.numero()), verdict.statut().name(), verdict.cle())));
        entites.flush();
        ajouterErreurs(lot);
        entites.flush();
    }

    @Override
    @Transactional
    public Optional<LotReprise> verrouiller(LocataireId locataire, LotRepriseId lot) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(LotRepriseJpa.class, new LotRepriseJpa.Cle(locataire.valeur(), lot.valeur()),
                LockModeType.PESSIMISTIC_WRITE)).map(this::reconstituer);
    }

    @Override
    @Transactional
    public void mettreAJour(LotReprise lot, VersionAgregat versionLue) {
        portee.appliquer(lot.locataire());
        LotRepriseJpa courant = entites.find(LotRepriseJpa.class, new LotRepriseJpa.Cle(lot.locataire().valeur(), lot.id().valeur()),
                LockModeType.PESSIMISTIC_WRITE);
        if (courant.suivi().version() != versionLue.numero()) {
            LotRepriseJpa.Trace derniere = courant.suivi().applications() > 0 ? courant.suivi().application() : courant.depot();
            throw new ModificationConcurrente(Optional.of(derniere.par()), derniere.le());
        }
        Trace application = lot.suivi().application().orElseThrow();
        courant.appliquer(etat(lot), new LotRepriseJpa.Suivi(trace(application), lot.suivi().applications(),
                lot.suivi().version().numero()));
        Map<Integer, VerdictLigne> verdicts = lot.verdicts().stream().collect(Collectors.toMap(VerdictLigne::numero, verdict -> verdict));
        lignes(lot.locataire(), lot.id()).forEach(ligne -> ligne.juger(verdicts.get(ligne.numero()).statut().name(),
                verdicts.get(ligne.numero()).cle()));
        erreurs(lot.locataire(), lot.id()).forEach(entites::remove);
        entites.flush();
        ajouterErreurs(lot);
        entites.flush();
    }

    private void ajouterErreurs(LotReprise lot) {
        lot.verdicts().forEach(verdict -> IntStream.range(0, verdict.erreurs().size()).forEach(rang -> entites.persist(
                new ErreurLigneLotJpa(new ErreurLigneLotJpa.Cle(lot.locataire().valeur(), lot.id().valeur(), verdict.numero(), rang),
                        verdict.erreurs().get(rang).colonne(), verdict.erreurs().get(rang).code()))));
    }

    private LotReprise reconstituer(LotRepriseJpa jpa) {
        LocataireId locataire = new LocataireId(jpa.locataireId());
        LotRepriseId id = new LotRepriseId(jpa.id());
        FichierLotJpa fichier = entites.find(FichierLotJpa.class, new FichierLotJpa.Cle(jpa.locataireId(), jpa.id()));
        Map<Integer, List<ErreurLecture>> erreurs = erreurs(locataire, id).stream().collect(Collectors.groupingBy(
                ErreurLigneLotJpa::numero, Collectors.mapping(erreur -> new ErreurLecture(erreur.colonne(), erreur.code()),
                        Collectors.toList())));
        List<VerdictLigne> verdicts = lignes(locataire, id).stream().map(ligne -> new VerdictLigne(ligne.numero(),
                StatutLigneReprise.valueOf(ligne.statut()), ligne.cle(), erreurs.getOrDefault(ligne.numero(), List.of()))).toList();
        LotRepriseJpa.Suivi suivi = jpa.suivi();
        Optional<Trace> application = suivi.applications() == 0 ? Optional.empty()
                : Optional.of(new Trace(new Acteur(suivi.application().par()), suivi.application().le()));
        return LotReprise.reconstituer(new LotReprise.Identite(id, locataire, jpa.demande().numero()),
                new LotReprise.Depot(new ContenuLot(new TypeReprise(jpa.demande().type()), jpa.demande().activer(),
                        Optional.ofNullable(jpa.demande().dateOuverture()), fichier.contenu()),
                        new Trace(new Acteur(jpa.depot().par()), jpa.depot().le())),
                new LotReprise.Suivi(application, suivi.applications(), new VersionAgregat(suivi.version())), verdicts);
    }

    private List<LigneLotJpa> lignes(LocataireId locataire, LotRepriseId lot) {
        return entites.createQuery(LIGNES, LigneLotJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("lot", lot.valeur()).getResultList();
    }

    private List<ErreurLigneLotJpa> erreurs(LocataireId locataire, LotRepriseId lot) {
        return entites.createQuery(ERREURS, ErreurLigneLotJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("lot", lot.valeur()).getResultList();
    }

    private static LotRepriseJpa.Trace trace(Trace trace) {
        return new LotRepriseJpa.Trace(trace.par().sujet(), trace.le());
    }

    private static LotRepriseJpa.Etat etat(LotReprise lot) {
        return new LotRepriseJpa.Etat(lot.etat().name(), lot.verdicts().size(), lot.nombre(StatutLigneReprise.A_APPLIQUER),
                lot.nombre(StatutLigneReprise.INCHANGEE), lot.nombre(StatutLigneReprise.APPLIQUEE), lot.nombre(StatutLigneReprise.REJETEE));
    }
}

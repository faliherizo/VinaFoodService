package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

/**
 * Seuils d'alerte des budgets du tenant (HQL, ADR 0189), écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet
 * si la ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresBudgetRepositoryAdaptateur implements ParametresBudgetRepository {

    private static final String LECTURE = """
            select p.seuilAvertissement, p.seuilCritique, p.version, p.modifiePar, p.modifieLe from ParametresBudgetJpa p
            where p.locataireId = :locataire""";
    private static final String INSERTION = """
            insert into ParametresBudgetJpa (locataireId, seuilAvertissement, seuilCritique, version, modifiePar, modifieLe)
            values (:locataire, :avertissement, :critique, :version, :par, :le) on conflict (locataireId) do nothing""";
    private static final String MISE_A_JOUR = """
            update ParametresBudgetJpa p set p.seuilAvertissement = :avertissement, p.seuilCritique = :critique, p.version = :version,
                   p.modifiePar = :par, p.modifieLe = :le
            where p.locataireId = :locataire and p.version = :versionLue""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresBudgetRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresBudget> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return entites.createQuery(LECTURE, Object[].class).setParameter("locataire", locataire.valeur()).getResultList().stream()
                .findFirst().map(colonnes -> new ParametresBudget(locataire, new SeuilsBudget((BigDecimal) colonnes[0],
                        (BigDecimal) colonnes[1]), new Revision(new VersionAgregat(((Number) colonnes[2]).longValue()),
                        Optional.of(new Acteur((String) colonnes[3])), (Instant) colonnes[4])));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresBudget parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createQuery(estPremiere ? INSERTION : MISE_A_JOUR);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("avertissement", parametres.seuils().avertissement()).setParameter("critique", parametres.seuils().critique())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresBudget.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}

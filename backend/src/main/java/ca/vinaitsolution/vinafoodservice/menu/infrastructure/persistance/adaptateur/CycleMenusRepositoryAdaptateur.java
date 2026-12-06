package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RepasCycleDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.MenuPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.sql.MenuSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant : {@link PorteeLocataire} avant tout appel, dans la même
 * transaction ; {@code persist} pour créer, {@code merge} pour les journées d'exception ; état, version et validation par une mise à
 * jour conditionnelle sur la version lue, repas remplacés et historique dans la même transaction (ADR 0120).
 */
@Repository
public class CycleMenusRepositoryAdaptateur implements CycleMenusRepository {

    /** États où les journées d'exception se modifient (CA-15). */
    private static final List<String> MODIFIABLES = Arrays.stream(EtatCycle.values()).filter(EtatCycle::estModifiable)
            .map(EtatCycle::name).toList();

    private final CycleMenusDepot depot;
    private final RepasCycleDepot repas;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant generateur;

    /** Les deux dépôts de l'agrégat. */
    public record Depots(CycleMenusDepot cycles, RepasCycleDepot repas) {
    }

    /** Portée du tenant et générateur des identifiants de l'historique (règle 6 : identifiants injectés). */
    public record Services(PorteeLocataire portee, GenerateurIdentifiant generateur) {
    }

    public CycleMenusRepositoryAdaptateur(Depots depots, EntityManager entites, Services services) {
        this.depot = depots.cycles();
        this.repas = depots.repas();
        this.entites = entites;
        this.portee = services.portee();
        this.generateur = services.generateur();
    }

    @Override
    @Transactional
    public void ajouter(CycleMenus cycle) {
        portee.appliquer(cycle.locataire());
        entites.persist(MenuPersistanceMappeur.enregistrement(cycle));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), cycle.valeur()).map(ligne -> MenuPersistanceMappeur.cycle(ligne,
                repas.findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur())));
    }

    @Override
    @Transactional
    public void mettreAJour(CycleMenus cycle) {
        portee.appliquer(cycle.locataire());
        int verrouille = entites.createQuery(MenuSql.VERROU_EXCEPTIONS).setParameter("locataire", cycle.locataire().valeur())
                .setParameter("id", cycle.id().valeur()).setParameter("versionLue", cycle.revision().version().numero())
                .setParameter("modifiables", MODIFIABLES).executeUpdate();
        if (verrouille == 0) {
            entites.clear();
            throw refus(charger(cycle.locataire(), cycle.id()).orElse(cycle));
        }
        entites.merge(MenuPersistanceMappeur.enregistrement(cycle));
        entites.flush();
        entites.clear();
    }

    /** Cycle soumis ou approuvé depuis la lecture : non modifiable ; sinon modifié depuis la lecture : version dépassée. */
    private static RuntimeException refus(CycleMenus courant) {
        if (!courant.etat().estModifiable()) {
            return new CycleNonModifiable();
        }
        return courant.revision().concurrente();
    }

    @Override
    @Transactional
    public void enregistrer(CycleMenus cycle, VersionAgregat versionLue) {
        portee.appliquer(cycle.locataire());
        if (ecrireSuivi(cycle, versionLue) == 0) {
            entites.clear();
            throw charger(cycle.locataire(), cycle.id()).orElse(cycle).revision().concurrente();
        }
        cycle.modifications().forEach(modification -> remplacer(cycle, modification));
        entites.flush();
        entites.clear();
    }

    private int ecrireSuivi(CycleMenus cycle, VersionAgregat versionLue) {
        CycleMenusJpa.Suivi suivi = MenuPersistanceMappeur.suivi(cycle);
        return entites.createQuery(MenuSql.MISE_A_JOUR_CYCLE).setParameter("etat", cycle.etat().name())
                .setParameter("version", suivi.version())
                .setParameter("par", suivi.modification().map(CycleMenusJpa.Evenement::par).orElse(null))
                .setParameter("le", suivi.modification().map(CycleMenusJpa.Evenement::le).orElse(null))
                .setParameter("soumisPar", suivi.soumission().map(CycleMenusJpa.Evenement::par).orElse(null))
                .setParameter("soumisLe", suivi.soumission().map(CycleMenusJpa.Evenement::le).orElse(null))
                .setParameter("decidePar", suivi.decision().map(CycleMenusJpa.Evenement::par).orElse(null))
                .setParameter("decideLe", suivi.decision().map(CycleMenusJpa.Evenement::le).orElse(null))
                .setParameter("commentaire", suivi.commentaireRetour().orElse(null))
                .setParameter("locataire", cycle.locataire().valeur()).setParameter("id", cycle.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
    }

    private void remplacer(CycleMenus cycle, ModificationMenu modification) {
        repasVise(MenuSql.SUPPRESSION_REPAS, cycle, modification).executeUpdate();
        List<RecetteId> apres = modification.changement().apres();
        if (!apres.isEmpty()) {
            repasVise(MenuSql.INSERTION_REPAS, cycle, modification).setParameter("choix", tableau(apres)).executeUpdate();
        }
        repasVise(MenuSql.INSERTION_MODIFICATION, cycle, modification).setParameter("id", generateur.nouveau())
                .setParameter("avant", tableau(modification.changement().avant())).setParameter("apres", tableau(apres))
                .setParameter("motif", modification.motif().map(Motif::valeur).orElse(null))
                .setParameter("auteur", modification.par().sujet()).setParameter("le", modification.le()).executeUpdate();
    }

    private Query repasVise(String sql, CycleMenus cycle, ModificationMenu modification) {
        return entites.createNativeQuery(sql).setParameter("locataire", cycle.locataire().valeur())
                .setParameter("cycle", cycle.id().valeur()).setParameter("jour", modification.repas().jour())
                .setParameter("typeRepas", modification.repas().typeRepas().valeur());
    }

    private static String tableau(List<RecetteId> mets) {
        return MenuSql.tableau(mets.stream().map(RecetteId::valeur).toList());
    }
}

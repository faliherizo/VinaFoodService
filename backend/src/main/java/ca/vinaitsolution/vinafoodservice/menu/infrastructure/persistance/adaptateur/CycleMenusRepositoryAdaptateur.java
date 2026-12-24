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
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ModificationMenuJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RepasCycleJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.VariantesColonnesJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.MenuPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
        CycleMenusJpa enregistrement = MenuPersistanceMappeur.enregistrement(cycle);
        if (depot.prendreSiModifiable(enregistrement, MODIFIABLES) == 0) {
            throw refus(charger(cycle.locataire(), cycle.id()).orElse(cycle));
        }
        entites.merge(enregistrement);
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
        if (depot.enregistrerSuivi(MenuPersistanceMappeur.enregistrement(cycle), versionLue.numero()) == 0) {
            throw charger(cycle.locataire(), cycle.id()).orElse(cycle).revision().concurrente();
        }
        cycle.modifications().forEach(modification -> remplacer(cycle, modification));
        entites.flush();
        entites.clear();
    }

    private void remplacer(CycleMenus cycle, ModificationMenu modification) {
        RepasCycleJpa.Cle vise = new RepasCycleJpa.Cle(cycle.locataire().valeur(), cycle.id().valeur(), modification.repas().jour(),
                modification.repas().typeRepas().valeur());
        ModificationMenu.Changement changement = modification.changement();
        List<UUID> apres = identifiants(changement.apres());
        VariantesColonnesJpa variantesApres = MenuPersistanceMappeur.colonnes(changement.variantesApres());
        repas.supprimer(vise);
        if (!apres.isEmpty()) {
            entites.persist(new RepasCycleJpa(vise, apres, variantesApres));
        }
        entites.persist(new ModificationMenuJpa(generateur.nouveau(), vise, new ModificationMenuJpa.Changement(
                identifiants(changement.avant()), apres, modification.motif().map(Motif::valeur), modification.par().sujet(),
                modification.le()), new ModificationMenuJpa.Variantes(MenuPersistanceMappeur.colonnes(changement.variantesAvant()),
                variantesApres)));
    }

    private static List<UUID> identifiants(List<RecetteId> mets) {
        return mets.stream().map(RecetteId::valeur).toList();
    }
}

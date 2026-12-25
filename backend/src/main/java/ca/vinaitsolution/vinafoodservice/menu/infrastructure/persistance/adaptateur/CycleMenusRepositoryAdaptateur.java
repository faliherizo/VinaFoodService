package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CommentaireCelluleDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RegleFigeeDepot;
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
 * transaction ; {@code persist} pour créer (repas repris d'une nouvelle version compris, VF-90), {@code merge} pour les journées
 * d'exception ; état, version et validation par une mise à jour conditionnelle sur la version lue, repas remplacés, historique,
 * commentaires par cellule et règles figées dans la même transaction (ADR 0120, 0205).
 */
@Repository
public class CycleMenusRepositoryAdaptateur implements CycleMenusRepository {

    private static final String USAGE_VERROU = "menu.cycle_menus.nouvelle-version";

    /** États où les journées d'exception se modifient (CA-15). */
    private static final List<String> MODIFIABLES = Arrays.stream(EtatCycle.values()).filter(EtatCycle::estModifiable)
            .map(EtatCycle::name).toList();

    private final CycleMenusDepot depot;
    private final RepasCycleDepot repas;
    private final SuiviDepots suivis;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant generateur;
    private final VerrouTransactionnel verrou;

    /** Les dépôts de l'agrégat. */
    public record Depots(CycleMenusDepot cycles, RepasCycleDepot repas, SuiviDepots suivis) {
    }

    /** Lignes du suivi tenues hors de la table du cycle (VF-90) : commentaires par cellule et règles figées. */
    public record SuiviDepots(CommentaireCelluleDepot commentaires, RegleFigeeDepot regles) {
    }

    /**
     * Portée du tenant, générateur des identifiants (règle 6 : identifiants injectés) et verrou de transaction qui sérialise la
     * création des nouvelles versions d'un tenant.
     */
    public record Services(PorteeLocataire portee, GenerateurIdentifiant generateur, VerrouTransactionnel verrou) {
    }

    public CycleMenusRepositoryAdaptateur(Depots depots, EntityManager entites, Services services) {
        this.depot = depots.cycles();
        this.repas = depots.repas();
        this.suivis = depots.suivis();
        this.entites = entites;
        this.portee = services.portee();
        this.generateur = services.generateur();
        this.verrou = services.verrou();
    }

    @Override
    @Transactional
    public void ajouter(CycleMenus cycle) {
        portee.appliquer(cycle.locataire());
        Optional<CycleId> precedente = cycle.lignee().precedente();
        if (precedente.isPresent()) {
            // Verrou de transaction par tenant : la vérification et l'insertion qui suivent sont sérialisées entre créations
            // simultanées ; la contrainte cycle_menus_precedente_uk reste le dernier rempart.
            verrou.prendre(CleVerrou.duTenant(USAGE_VERROU, cycle.locataire()));
            if (depot.findByLocataireIdAndPrecedenteId(cycle.locataire().valeur(), precedente.get().valeur()).isPresent()) {
                throw new NouvelleVersionExistante();
            }
        }
        entites.persist(MenuPersistanceMappeur.enregistrement(cycle));
        entites.flush();
        MenuPersistanceMappeur.repas(cycle).forEach(entites::persist);
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), cycle.valeur()).map(ligne -> MenuPersistanceMappeur.cycle(ligne,
                repas.findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur()),
                new MenuPersistanceMappeur.LignesSuivi(
                        suivis.commentaires().findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur()),
                        suivis.regles().findByLocataireIdAndCycleIdOrderByRegleIdAsc(locataire.valeur(), cycle.valeur()))));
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
        suivis.commentaires().supprimer(cycle.locataire().valeur(), cycle.id().valeur());
        MenuPersistanceMappeur.commentaires(cycle, generateur::nouveau).forEach(entites::persist);
        if (cycle.etat() == EtatCycle.APPROUVE) {
            MenuPersistanceMappeur.reglesFigees(cycle, generateur::nouveau).forEach(entites::persist);
        }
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
            entites.persist(new RepasCycleJpa(vise, apres, variantesApres, MenuPersistanceMappeur.recommandes(cycle, modification.repas())));
        }
        entites.persist(new ModificationMenuJpa(generateur.nouveau(), vise, new ModificationMenuJpa.Changement(
                identifiants(changement.avant()), apres, ecartes(changement), modification.motif().map(Motif::valeur),
                modification.par().sujet(), modification.le()),
                new ModificationMenuJpa.Variantes(MenuPersistanceMappeur.colonnes(changement.variantesAvant()), variantesApres)));
    }

    /** Mets recommandés écartés, dans l'ordre où ils étaient servis. */
    private static List<UUID> ecartes(ModificationMenu.Changement changement) {
        return changement.avant().stream().filter(changement.recommandesEcartes()::contains).map(RecetteId::valeur).toList();
    }

    private static List<UUID> identifiants(List<RecetteId> mets) {
        return mets.stream().map(RecetteId::valeur).toList();
    }
}

package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ResultatOperationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.politique.PolitiqueFenetreHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Rejoue un lot de saisies de la tablette dans l'ordre (VF-15, ADR 0102, 0153). Chaque saisie a sa propre unité de travail : sa clé
 * est réservée au journal d'idempotence, puis la commande publiée du module cible l'applique ; un refus ou un conflit annule les deux.
 * Une clé déjà inscrite rend « doublon » sans rien réécrire. Un conflit n'est jamais résolu ici : il est rendu à la personne.
 */
public class SynchroniserLotGestionnaire {

    private final Map<TypeOperation, ExecutantOperation> executants;
    private final Depots depots;
    private final Services services;

    /** Journal d'idempotence et paramètres du tenant. */
    public record Depots(OperationsSynchroniseesRepository journal, ParametresSynchronisationLecture parametres) {

        public Depots {
            Objects.requireNonNull(journal, "journal");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    /** Unité de travail, horloge et annuaire des auteurs (nom affiché de l'auteur d'un conflit). */
    public record Services(UniteDeTravail unite, Horloge horloge, AnnuaireAuteurs annuaire) {

        public Services {
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(horloge, "horloge");
            Objects.requireNonNull(annuaire, "annuaire");
        }
    }

    public SynchroniserLotGestionnaire(List<ExecutantOperation> executants, Depots depots, Services services) {
        this.executants = new EnumMap<>(TypeOperation.class);
        executants.forEach(executant -> this.executants.put(executant.type(), executant));
        this.depots = depots;
        this.services = services;
    }

    public List<ResultatOperationVue> traiter(SynchroniserLotCommande commande) {
        PolitiqueFenetreHorsLigne fenetre = new PolitiqueFenetreHorsLigne(depots.parametres().duree(commande.locataire())
                .orElse(DureeHorsLigne.PAR_DEFAUT));
        return commande.operations().stream().map(operation -> rejouer(commande, operation, fenetre)).toList();
    }

    private ResultatOperationVue rejouer(SynchroniserLotCommande commande, SynchroniserLotCommande.OperationSaisie operation,
                                         PolitiqueFenetreHorsLigne fenetre) {
        UUID cle = operation.id().valeur();
        try {
            return services.unite().executer(() -> appliquer(commande, operation, fenetre));
        } catch (ModificationConcurrente concurrente) {
            return ResultatOperationVue.conflit(cle, concurrente.code(), Optional.of(new ResultatOperationVue.ConflitServeur(
                    concurrente.sujetAuteur().flatMap(sujet -> services.annuaire().nomAffiche(commande.locataire(), new Acteur(sujet))),
                    concurrente.modifieLe())));
        } catch (ConflitMetier conflit) {
            return ResultatOperationVue.conflit(cle, conflit.code(), Optional.empty());
        } catch (ValidationEchouee invalide) {
            return ResultatOperationVue.refusee(cle, invalide.erreurs().getFirst().code());
        } catch (ExceptionMetier refus) {
            return ResultatOperationVue.refusee(cle, refus.code());
        }
    }

    private ResultatOperationVue appliquer(SynchroniserLotCommande commande, SynchroniserLotCommande.OperationSaisie operation,
                                           PolitiqueFenetreHorsLigne fenetre) {
        SynchroniserLotCommande.Charge charge = operation.charge();
        OperationRecue recue = new OperationRecue(operation.id(), charge.type(), commande.auteur(), operation.saisieLe(),
                services.horloge().maintenant());
        if (!depots.journal().reserver(commande.locataire(), recue)) {
            return ResultatOperationVue.doublon(operation.id().valeur());
        }
        fenetre.verifier(operation.saisieLe(), recue.recueLe());
        ExecutantOperation executant = Optional.ofNullable(executants.get(charge.type()))
                .orElseThrow(() -> new IllegalStateException("Aucun exécutant pour " + charge.type()));
        return ResultatOperationVue.appliquee(operation.id().valeur(), executant.executer(commande.locataire(), charge,
                commande.auteur()));
    }
}

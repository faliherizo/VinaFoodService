package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ArticleProposeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.DemandeTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.EtapeDemandeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ArticleProposeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.DemandeTraiteurJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.EtapeDemandeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.TraiteurPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Demandes de traiteur du tenant (ADR 0009) : la demande s'écrit sous verrou optimiste — insertion à la version 0, sinon mise à jour
 * conditionnelle sur la version chargée (0 ligne ⇒ écriture concurrente, 409 nommant la dernière étape) ; le journal et la
 * proposition ne reçoivent que des insertions, à identifiants dérivés de la demande et du rang.
 */
public class DemandeTraiteurRepositoryAdaptateur implements DemandeTraiteurRepository {

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts de la demande, de son journal et de sa proposition. */
    public record Depots(DemandeTraiteurDepot demandes, EtapeDemandeDepot etapes, ArticleProposeDepot articles) {

        public Depots {
            Objects.requireNonNull(demandes, "demandes");
            Objects.requireNonNull(etapes, "etapes");
            Objects.requireNonNull(articles, "articles");
        }
    }

    public DemandeTraiteurRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DemandeTraiteur> charger(LocataireId locataire, DemandeId id) {
        portee.appliquer(locataire);
        return depots.demandes().findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ligne -> TraiteurPersistanceMappeur.demande(
                ligne, depots.etapes().findFirst50ByLocataireIdAndDemandeIdOrderByRangAsc(locataire.valeur(), id.valeur()),
                depots.articles().findFirst30ByLocataireIdAndDemandeIdOrderByRangAsc(locataire.valeur(), id.valeur())));
    }

    @Override
    @Transactional
    public void enregistrer(DemandeTraiteur demande) {
        portee.appliquer(demande.identite().locataire());
        ecrire(demande);
        ajouterEtapes(demande);
        if (demande.etapesNouvelles().stream().anyMatch(etape -> etape.etat() == EtatDemandeTraiteur.ACCEPTEE)) {
            ajouterProposition(demande);
        }
        entites.flush();
        entites.clear();
    }

    /** La demande part avant ses étapes et ses articles, dont la clé étrangère n'est pas connue d'Hibernate. */
    private void ecrire(DemandeTraiteur demande) {
        DemandeTraiteurJpa ligne = TraiteurPersistanceMappeur.jpa(demande);
        if (demande.estNeuve()) {
            entites.persist(ligne);
            entites.flush();
        } else if (depots.demandes().mettreAJour(ligne, demande.versionChargee().numero()) == 0) {
            Etape derniere = charger(demande.identite().locataire(), demande.identite().id()).orElseThrow().etapes().getLast();
            throw new ModificationConcurrente(Optional.of(derniere.par().sujet()), derniere.le());
        }
    }

    private void ajouterEtapes(DemandeTraiteur demande) {
        List<Etape> nouvelles = demande.etapesNouvelles();
        for (int i = 0; i < nouvelles.size(); i++) {
            int rang = demande.rangPremiereNouvelle() + i;
            entites.persist(TraiteurPersistanceMappeur.jpa(new EtapeDemandeJpa.Cle(demande.identite().locataire().valeur(),
                    derive(demande, "etape:" + rang)), demande.identite().id(), rang, nouvelles.get(i)));
        }
    }

    private void ajouterProposition(DemandeTraiteur demande) {
        List<ArticlePropose> articles = demande.acceptation().orElseThrow().proposition().articles();
        for (int rang = 0; rang < articles.size(); rang++) {
            entites.persist(TraiteurPersistanceMappeur.jpa(new ArticleProposeJpa.Cle(demande.identite().locataire().valeur(),
                    derive(demande, "article:" + rang)), demande.identite().id(), rang, articles.get(rang)));
        }
    }

    private static UUID derive(DemandeTraiteur demande, String suffixe) {
        return UUID.nameUUIDFromBytes((demande.identite().id().valeur() + ":" + suffixe).getBytes(StandardCharsets.UTF_8));
    }
}

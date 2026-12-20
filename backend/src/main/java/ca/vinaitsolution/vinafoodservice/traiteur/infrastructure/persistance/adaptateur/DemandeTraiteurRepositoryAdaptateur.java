package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ArticleProposeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.DemandeTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.EtapeDemandeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.TraiteurPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.sql.TraiteurSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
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

    /** Dépôts lus. */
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
        DemandeTraiteur.Identite identite = demande.identite();
        portee.appliquer(identite.locataire());
        Query ecriture = entites.createNativeQuery(demande.estNeuve() ? TraiteurSql.INSERTION_DEMANDE : TraiteurSql.MISE_A_JOUR_DEMANDE);
        if (demande.estNeuve()) {
            ecriture.setParameter("site", identite.site().valeur()).setParameter("demandeur", identite.demandeur().sujet())
                    .setParameter("le", demande.etapes().getFirst().le());
        } else {
            ecriture.setParameter("versionChargee", demande.versionChargee().numero());
        }
        if (ecrire(ecriture, demande) == 0) {
            entites.clear();
            Etape derniere = charger(identite.locataire(), identite.id()).orElseThrow().etapes().getLast();
            throw new ModificationConcurrente(Optional.of(derniere.par().sujet()), derniere.le());
        }
        ajouterEtapes(demande);
        if (demande.etapesNouvelles().stream().anyMatch(etape -> etape.etat() == EtatDemandeTraiteur.ACCEPTEE)) {
            ajouterProposition(demande);
        }
        entites.clear();
    }

    private static int ecrire(Query ecriture, DemandeTraiteur demande) {
        Besoin besoin = demande.besoin();
        Optional<DemandeTraiteur.Acceptation> acceptation = demande.acceptation();
        return ecriture.setParameter("locataire", demande.identite().locataire().valeur())
                .setParameter("id", demande.identite().id().valeur()).setParameter("type", besoin.type().valeur())
                .setParameter("jour", besoin.moment().jour()).setParameter("heure", besoin.moment().heure())
                .setParameter("personnes", besoin.personnes()).setParameter("lieu", besoin.lieu().valeur())
                .setParameter("restrictions", besoin.restrictions().map(TexteBorne::valeur).orElse(null))
                .setParameter("remarques", besoin.remarques().map(TexteBorne::valeur).orElse(null))
                .setParameter("etat", demande.etat().name())
                .setParameter("message", demande.message().map(TexteBorne::valeur).orElse(null))
                .setParameter("cout", acceptation.map(retenue -> retenue.cout().montant()).orElse(null))
                .setParameter("partiel", acceptation.map(retenue -> retenue.cout().estPartiel()).orElse(null))
                .setParameter("courriel", demande.avis().map(CourrielAvis::valeur).orElse(null))
                .setParameter("version", demande.versionSuivante().numero()).executeUpdate();
    }

    private void ajouterEtapes(DemandeTraiteur demande) {
        List<Etape> nouvelles = demande.etapesNouvelles();
        for (int i = 0; i < nouvelles.size(); i++) {
            int rang = demande.rangPremiereNouvelle() + i;
            Etape etape = nouvelles.get(i);
            entites.createNativeQuery(TraiteurSql.INSERTION_ETAPE).setParameter("locataire", demande.identite().locataire().valeur())
                    .setParameter("id", derive(demande, "etape:" + rang)).setParameter("demande", demande.identite().id().valeur())
                    .setParameter("rang", rang).setParameter("etat", etape.etat().name()).setParameter("par", etape.par().sujet())
                    .setParameter("le", etape.le()).setParameter("message", etape.message().map(TexteBorne::valeur).orElse(null))
                    .executeUpdate();
        }
    }

    private void ajouterProposition(DemandeTraiteur demande) {
        List<ArticlePropose> articles = demande.acceptation().orElseThrow().proposition().articles();
        for (int rang = 0; rang < articles.size(); rang++) {
            ArticlePropose article = articles.get(rang);
            entites.createNativeQuery(TraiteurSql.INSERTION_ARTICLE).setParameter("locataire", demande.identite().locataire().valeur())
                    .setParameter("id", derive(demande, "article:" + rang)).setParameter("demande", demande.identite().id().valeur())
                    .setParameter("rang", rang).setParameter("nature", article.nature().name()).setParameter("objet", article.objetId())
                    .setParameter("nom", article.nom()).setParameter("quantite", article.quantite())
                    .setParameter("unite", article.uniteId().orElse(null)).executeUpdate();
        }
    }

    private static UUID derive(DemandeTraiteur demande, String suffixe) {
        return UUID.nameUUIDFromBytes((demande.identite().id().valeur() + ":" + suffixe).getBytes(StandardCharsets.UTF_8));
    }
}

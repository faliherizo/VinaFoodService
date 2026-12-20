package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.AnnulerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeciderDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeposerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ModifierDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerImputationTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerParametresTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ServirDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandesSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.EstimerCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireImputationTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireParametresTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ListerMetsTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.MesDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.RechercherDenreesTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ReferencesTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.ChiffrageService;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EstimationCout;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureBesoin;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PreparationProposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Banc d'essai du traiteur : un tenant, un site ouvert (la résidence), un type de service en vigueur, un mets chiffré et une denrée
 * active ; maintenant = {@link TraiteurFabrique#MAINTENANT}. La portée couvre tout le tenant, sauf restriction posée par le test.
 */
public final class BancTraiteur {

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final HorlogeReglable horloge = new HorlogeReglable(TraiteurFabrique.MAINTENANT);
    public final DemandesTraiteurMemoire demandes = new DemandesTraiteurMemoire();
    public final ImputationTraiteurMemoire imputations = new ImputationTraiteurMemoire();
    /** Valeur des sorties d'inventaire par demande servie ; 0 $ pour une demande absente. */
    public final Map<DemandeId, BigDecimal> sorties = new HashMap<>();
    public final SourcesTraiteurFixes sources = new SourcesTraiteurFixes();
    public final List<EvenementDomaine> publies = new ArrayList<>();
    /** Sites autorisés par permission ; une permission absente vaut sur tout le tenant. */
    public final Map<String, Set<UUID>> restrictions = new HashMap<>();
    public final PorteeUtilisateur portee = permission -> Optional.ofNullable(restrictions.get(permission));
    public final Map<String, String> noms = new HashMap<>();
    public final AnnuaireAuteurs annuaire = (tenant, auteur) -> Optional.ofNullable(noms.get(auteur.sujet()));
    /** Unités de travail exécutées : une écriture et ses événements en forment une seule. */
    public final AtomicInteger unites = new AtomicInteger();
    public final UniteDeTravail unite = travail -> {
        unites.incrementAndGet();
        travail.run();
    };
    public final EnvironnementTraiteur environnement = new EnvironnementTraiteur(horloge, UUID::randomUUID, publies::add, unite);
    public final PorteeTraiteur porteeTraiteur = new PorteeTraiteur(portee, sources);
    public final SiteId residence = sources.ouvrir("Résidence Nord");
    public final UUID buffet = sources.designer(ReferencesTraiteur.ROLE_TYPES, "BUFFET", true);
    public final UUID pouding = sources.inscrireMets("Pouding");
    public final UUID lait = sources.inscrireDenree("Lait", true).id();

    public BancTraiteur() {
        sources.designer(ReferencesTraiteur.ROLE_UNITES, "KG", true);
        sources.couter(pouding, "1.20", false);
    }

    /** Restreint une permission aux sites donnés. */
    public void restreindre(String permission, SiteId... sites) {
        restrictions.put(permission, Set.copyOf(java.util.Arrays.stream(sites).map(SiteId::valeur).toList()));
    }

    public LectureBesoin lecture() {
        return new LectureBesoin(sources, demandes, horloge);
    }

    public PreparationProposition preparation() {
        return new PreparationProposition(sources.mets(), sources.denrees());
    }

    public DeposerDemandeGestionnaire deposer() {
        return new DeposerDemandeGestionnaire(demandes, porteeTraiteur, lecture(), environnement);
    }

    public ModifierDemandeGestionnaire modifier() {
        return new ModifierDemandeGestionnaire(demandes, sources, lecture(), horloge);
    }

    public AnnulerDemandeGestionnaire annuler() {
        return new AnnulerDemandeGestionnaire(demandes, horloge);
    }

    public DeciderDemandeGestionnaire decider() {
        return new DeciderDemandeGestionnaire(demandes, porteeTraiteur, new DeciderDemandeGestionnaire.Services(preparation(),
                new EstimationCout(sources)), environnement);
    }

    public ChiffrageService chiffrage() {
        return new ChiffrageService((tenant, site, demande, articles) -> sorties.getOrDefault(demande, BigDecimal.ZERO), imputations,
                imputations);
    }

    public ServirDemandeGestionnaire servir() {
        return new ServirDemandeGestionnaire(demandes, porteeTraiteur, environnement, chiffrage());
    }

    public RemplacerImputationTraiteurGestionnaire parametrerImputation() {
        return new RemplacerImputationTraiteurGestionnaire(imputations, new LectureImputation(sources), horloge);
    }

    public LireImputationTraiteurGestionnaire lireImputation() {
        return new LireImputationTraiteurGestionnaire(imputations);
    }

    public RemplacerParametresTraiteurGestionnaire parametrer() {
        return new RemplacerParametresTraiteurGestionnaire(demandes, horloge);
    }

    public ReferencesTraiteurGestionnaire references() {
        return new ReferencesTraiteurGestionnaire(sources, sources, portee, demandes);
    }

    public MesDemandesGestionnaire mesDemandes() {
        return new MesDemandesGestionnaire(demandes, sources);
    }

    public DemandesSiteGestionnaire demandesSite() {
        return new DemandesSiteGestionnaire(demandes, porteeTraiteur, annuaire);
    }

    public DemandeGestionnaire demande() {
        return new DemandeGestionnaire(demandes, porteeTraiteur, annuaire, imputations);
    }

    public EstimerCoutGestionnaire estimer() {
        return new EstimerCoutGestionnaire(porteeTraiteur, preparation(), new EstimationCout(sources));
    }

    public ListerMetsTraiteurGestionnaire mets() {
        return new ListerMetsTraiteurGestionnaire(sources.mets());
    }

    public RechercherDenreesTraiteurGestionnaire denrees() {
        return new RechercherDenreesTraiteurGestionnaire(sources.denrees());
    }

    public LireParametresTraiteurGestionnaire lireParametres() {
        return new LireParametresTraiteurGestionnaire(demandes);
    }
}

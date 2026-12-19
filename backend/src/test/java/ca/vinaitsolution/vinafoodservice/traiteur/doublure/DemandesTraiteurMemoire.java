package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ArticleProposeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.BesoinVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.EtapeDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Doublure en mémoire des demandes et des paramètres du traiteur, conforme au contrat {@link DemandesTraiteurContrat}. */
public class DemandesTraiteurMemoire implements DemandeTraiteurRepository, ParametresTraiteurRepository, DemandesLecture,
        ParametresTraiteurLecture {

    private final Map<Cle, DemandeTraiteur> demandes = new HashMap<>();
    private final Map<LocataireId, ParametresTraiteur> parametres = new HashMap<>();

    private record Cle(LocataireId locataire, DemandeId id) {
    }

    @Override
    public Optional<DemandeTraiteur> charger(LocataireId locataire, DemandeId id) {
        return Optional.ofNullable(demandes.get(new Cle(locataire, id))).map(lue -> copie(lue, lue.versionChargee()));
    }

    @Override
    public void enregistrer(DemandeTraiteur demande) {
        Cle cle = new Cle(demande.identite().locataire(), demande.identite().id());
        DemandeTraiteur enregistree = demandes.get(cle);
        boolean estAJour = demande.estNeuve() ? enregistree == null
                : enregistree != null && enregistree.versionChargee().equals(demande.versionChargee());
        if (!estAJour) {
            Etape derniere = enregistree.etapes().getLast();
            throw new ModificationConcurrente(Optional.of(derniere.par().sujet()), derniere.le());
        }
        demandes.put(cle, copie(demande, demande.versionSuivante()));
    }

    private static DemandeTraiteur copie(DemandeTraiteur demande, VersionAgregat version) {
        return new DemandeTraiteur(demande.identite(), demande.besoin(), new DemandeTraiteur.Etat(demande.etat(), demande.acceptation(),
                demande.avis(), demande.etapes(), version));
    }

    @Override
    public Optional<ParametresTraiteur> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(lus -> new ParametresTraiteur(locataire, lus.reglages(), lus.revision()));
    }

    @Override
    public void enregistrer(ParametresTraiteur nouveaux, VersionAgregat versionLue) {
        VersionAgregat courante = charger(nouveaux.locataire()).map(lus -> lus.revision().version()).orElse(VersionAgregat.INITIALE);
        if (!courante.equals(versionLue)) {
            throw parametres.get(nouveaux.locataire()).revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), new ParametresTraiteur(nouveaux.locataire(), nouveaux.reglages(),
                nouveaux.revision()));
    }

    @Override
    public Optional<ParametresTraiteurVue> parametres(LocataireId locataire) {
        return charger(locataire).map(lus -> new ParametresTraiteurVue(lus.delai().heures(), lus.estAvisCourrielActif(),
                lus.revision().version().numero()));
    }

    @Override
    public Page<DemandeResumeVue> duDemandeur(LocataireId locataire, Acteur demandeur, Pagination pagination) {
        return page(locataire, demande -> demande.estDemandeePar(demandeur), Comparator.comparing(
                (DemandeTraiteur demande) -> demande.etapes().getFirst().le()).reversed(), pagination);
    }

    @Override
    public Page<DemandeResumeVue> duSite(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
        return page(locataire, demande -> demande.identite().site().equals(criteres.site()) && criteres.etats().contains(demande.etat()),
                Comparator.comparing((DemandeTraiteur demande) -> demande.besoin().moment().jour())
                        .thenComparing(demande -> demande.besoin().moment().heure()), pagination);
    }

    @Override
    public Optional<DemandeDetailVue> detail(LocataireId locataire, DemandeId demande) {
        return charger(locataire, demande).map(lue -> new DemandeDetailVue(resume(lue), lue.acceptation().map(retenue -> retenue
                .proposition().articles().stream().map(article -> new ArticleProposeVue(article.nature().name(), article.objetId(),
                        article.nom(), article.quantite(), article.uniteId())).toList()).orElseGet(List::of),
                lue.acceptation().map(retenue -> new CoutEstimeVue(Optional.of(retenue.cout().montant()), retenue.cout().estPartiel())),
                lue.etapes().stream().map(etape -> new EtapeDemandeVue(etape.etat().name(), etape.le(), etape.message()
                        .map(TexteBorne::valeur))).toList()));
    }

    private Page<DemandeResumeVue> page(LocataireId locataire, Predicate<DemandeTraiteur> filtre, Comparator<DemandeTraiteur> ordre,
                                        Pagination pagination) {
        List<DemandeTraiteur> retenues = demandes.values().stream().filter(demande -> demande.identite().locataire().equals(locataire))
                .filter(filtre).sorted(ordre).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).map(DemandesTraiteurMemoire::resume)
                .toList(), pagination.page(), pagination.taille(), retenues.size());
    }

    private static DemandeResumeVue resume(DemandeTraiteur demande) {
        Besoin besoin = demande.besoin();
        return new DemandeResumeVue(demande.identite().id().valeur(), demande.identite().site().valeur(), new BesoinVue(
                besoin.type().valeur(), besoin.moment().jour(), besoin.moment().heure(), besoin.personnes(), besoin.lieu().valeur(),
                besoin.restrictions().map(TexteBorne::valeur), besoin.remarques().map(TexteBorne::valeur)), demande.etat().name(),
                demande.message().map(TexteBorne::valeur), new DemandeResumeVue.Depot(demande.identite().demandeur().sujet(),
                demande.etapes().getFirst().le()), demande.avis().map(CourrielAvis::valeur));
    }
}

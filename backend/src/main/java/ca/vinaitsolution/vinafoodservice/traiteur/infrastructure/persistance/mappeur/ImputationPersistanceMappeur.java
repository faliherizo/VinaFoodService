package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.CoutServiceJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ForfaitTypeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresImputationJpa;

import java.util.List;
import java.util.Optional;

/** Passage des lignes de l'imputation des services de traiteur aux agrégats et aux vues, et des agrégats aux lignes (ADR 0176). */
public final class ImputationPersistanceMappeur {

    private ImputationPersistanceMappeur() {
    }

    public static ImputationTraiteur imputation(LocataireId locataire, ParametresImputationJpa ligne, List<ForfaitTypeJpa> forfaits) {
        ParametresImputationJpa.Contenu contenu = ligne.contenu();
        return new ImputationTraiteur(locataire, new ImputationTraiteur.Reglages(CategorieImputation.valueOf(contenu.categorie()),
                forfaits.stream().map(forfait -> new ForfaitParPersonne(new TypeTraiteurId(forfait.typeTraiteurId()),
                        forfait.montantParPersonne())).toList()),
                new Revision(new VersionAgregat(contenu.version()), Optional.of(new Acteur(contenu.par())), contenu.le()));
    }

    public static ImputationTraiteurVue vue(ParametresImputationJpa ligne, List<ForfaitTypeJpa> forfaits) {
        ParametresImputationJpa.Contenu contenu = ligne.contenu();
        return new ImputationTraiteurVue(contenu.categorie(), forfaits.stream().map(forfait -> new ImputationTraiteurVue.Forfait(
                forfait.typeTraiteurId(), forfait.montantParPersonne())).toList(), contenu.version());
    }

    public static ParametresImputationJpa jpa(ImputationTraiteur imputation) {
        Revision revision = imputation.revision();
        return new ParametresImputationJpa(imputation.locataire().valeur(), new ParametresImputationJpa.Contenu(
                imputation.reglages().categorie().name(), revision.version().numero(), revision.auteur().orElseThrow().sujet(),
                revision.le()));
    }

    public static CoutServiceJpa jpa(CoutService cout) {
        CoutService.Identite identite = cout.identite();
        CoutService.Chiffrage chiffrage = cout.chiffrage();
        return new CoutServiceJpa(new CoutServiceJpa.Cle(identite.locataire().valeur(), identite.demande().valeur()),
                identite.site().valeur(), new CoutServiceJpa.Montants(chiffrage.valeurSorties(), chiffrage.forfaitParPersonne(),
                chiffrage.personnes(), chiffrage.montant()), new CoutServiceJpa.Imputation(cout.categorie().name(), cout.reference(),
                cout.etabliLe()));
    }

    public static CoutServiceVue vue(CoutServiceJpa ligne) {
        CoutServiceJpa.Imputation imputation = ligne.imputation();
        CoutServiceJpa.Montants montants = ligne.montants();
        return new CoutServiceVue(imputation.reference(), imputation.categorie(), imputation.etabliLe(), Optional.of(
                new CoutServiceVue.Montants(montants.valeurSorties(), montants.forfaitParPersonne(), montants.personnes(),
                        montants.montant())));
    }
}

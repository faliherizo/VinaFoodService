package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire de l'imputation des services de traiteur, conforme au contrat {@link ImputationTraiteurContrat}. */
public class ImputationTraiteurMemoire implements ImputationTraiteurRepository, ImputationTraiteurLecture, CoutsServiceRepository,
        CoutsServiceLecture {

    private final Map<LocataireId, ImputationTraiteur> imputations = new HashMap<>();
    private final Map<Cle, CoutService> couts = new HashMap<>();

    private record Cle(LocataireId locataire, DemandeId demande) {
    }

    @Override
    public Optional<ImputationTraiteur> charger(LocataireId locataire) {
        return Optional.ofNullable(imputations.get(locataire))
                .map(lue -> new ImputationTraiteur(locataire, lue.reglages(), lue.revision()));
    }

    @Override
    public void enregistrer(ImputationTraiteur imputation, VersionAgregat versionLue) {
        ImputationTraiteur courante = imputations.get(imputation.locataire());
        VersionAgregat version = courante == null ? VersionAgregat.INITIALE : courante.revision().version();
        if (!version.equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        imputations.put(imputation.locataire(), new ImputationTraiteur(imputation.locataire(), imputation.reglages(),
                imputation.revision()));
    }

    @Override
    public Optional<ImputationTraiteurVue> imputation(LocataireId locataire) {
        return charger(locataire).map(lue -> new ImputationTraiteurVue(lue.reglages().categorie().name(), lue.reglages().forfaits()
                .stream().map(forfait -> new ImputationTraiteurVue.Forfait(forfait.type().valeur(), forfait.montant())).toList(),
                lue.revision().version().numero()));
    }

    @Override
    public boolean consigner(CoutService cout) {
        return couts.putIfAbsent(new Cle(cout.identite().locataire(), cout.identite().demande()), cout) == null;
    }

    @Override
    public Optional<CoutServiceVue> du(LocataireId locataire, DemandeId demande) {
        return Optional.ofNullable(couts.get(new Cle(locataire, demande))).map(cout -> new CoutServiceVue(cout.reference(),
                cout.categorie().name(), cout.etabliLe(), Optional.of(new CoutServiceVue.Montants(cout.chiffrage().valeurSorties(),
                cout.chiffrage().forfaitParPersonne(), cout.chiffrage().personnes(), cout.chiffrage().montant()))));
    }
}

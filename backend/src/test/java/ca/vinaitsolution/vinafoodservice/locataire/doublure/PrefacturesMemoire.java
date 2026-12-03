package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.EntetePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des préfactures : une par tenant et par période, comme la contrainte d'unicité de la table. */
public class PrefacturesMemoire implements PrefactureRepository, PrefactureLecture {

    private final Map<PrefactureId, Prefacture> prefactures = new HashMap<>();

    @Override
    public void enregistrer(Prefacture prefacture) {
        prefactures.put(prefacture.id(), copie(prefacture));
    }

    @Override
    public Optional<Prefacture> charger(PrefactureId id) {
        return Optional.ofNullable(prefactures.get(id)).map(PrefacturesMemoire::copie);
    }

    @Override
    public Optional<Prefacture> chargerPour(LocataireId locataire, Periode periode) {
        return prefactures.values().stream().filter(prefacture -> prefacture.tenant().id().equals(locataire.valeur())
                && prefacture.periode().equals(periode)).findFirst().map(PrefacturesMemoire::copie);
    }

    @Override
    public List<PrefactureVue> parPeriode(Periode periode) {
        return prefactures.values().stream().filter(prefacture -> prefacture.periode().equals(periode))
                .sorted(Comparator.comparing(prefacture -> prefacture.tenant().code())).map(PrefacturesMemoire::vue).toList();
    }

    private static Prefacture copie(Prefacture prefacture) {
        return new Prefacture(new EntetePrefacture(prefacture.id(), prefacture.periode(), prefacture.tenant()), prefacture.detail(),
                prefacture.validation());
    }

    private static PrefactureVue vue(Prefacture prefacture) {
        return new PrefactureVue(prefacture.id().valeur(), prefacture.periode().valeur(), new PrefactureVue.TenantVue(prefacture.tenant().id(),
                prefacture.tenant().code(), prefacture.tenant().nom()), prefacture.detail().lignes().stream().map(ligne ->
                new PrefactureVue.LigneVue(ligne.type().name(), ligne.reference(), ligne.quantite(), ligne.prixUnitaire().valeur(),
                        ligne.montant().valeur())).toList(), prefacture.detail().taxes().stream().map(taxe -> new PrefactureVue.TaxeLigneVue(
                taxe.taxe().code(), taxe.taxe().libelle(), taxe.taxe().taux().pourcentage(), taxe.montant().valeur())).toList(),
                new PrefactureVue.Totaux(prefacture.detail().sousTotal().valeur(), prefacture.detail().total().valeur()),
                prefacture.validation().map(validation -> new PrefactureVue.ValidationVue(validation.par(), validation.le())));
    }
}

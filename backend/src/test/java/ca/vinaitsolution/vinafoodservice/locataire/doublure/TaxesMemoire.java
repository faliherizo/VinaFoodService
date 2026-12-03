package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeTaxeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des taxes de la plateforme. */
public class TaxesMemoire implements TaxeRepository, TaxeLecture {

    private final Map<TaxeId, Taxe> taxes = new HashMap<>();

    @Override
    public void ajouter(Taxe taxe) {
        if (taxes.values().stream().anyMatch(existante -> existante.code().equals(taxe.code()))) {
            throw new CodeTaxeDejaUtilise();
        }
        taxes.put(taxe.id(), copie(taxe));
    }

    @Override
    public void mettreAJour(Taxe taxe) {
        taxes.replace(taxe.id(), copie(taxe));
    }

    @Override
    public Optional<Taxe> charger(TaxeId id) {
        return Optional.ofNullable(taxes.get(id)).map(TaxesMemoire::copie);
    }

    @Override
    public List<TaxeVue> toutes() {
        return taxes.values().stream().map(taxe -> new TaxeVue(taxe.id().valeur(), taxe.code().valeur(), taxe.definition().libelle(),
                taxe.definition().taux().pourcentage(), taxe.definition().ordre(), taxe.definition().estActive()))
                .sorted(Comparator.comparingInt(TaxeVue::ordre).thenComparing(TaxeVue::code)).toList();
    }

    private static Taxe copie(Taxe taxe) {
        return new Taxe(taxe.id(), taxe.code(), taxe.definition());
    }
}

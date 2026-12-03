package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Tarif d'une offre (MT-10 c, règle 1) : abonnement par période, licence au-delà du quota, chaque module optionnel actif. */
public record TarifOffre(Montant abonnement, Montant licenceEnSus, Map<CodeModule, Montant> modules) {

    public static final TarifOffre GRATUIT = new TarifOffre(Montant.ZERO, Montant.ZERO, Map.of());

    public TarifOffre {
        Objects.requireNonNull(abonnement, "abonnement");
        Objects.requireNonNull(licenceEnSus, "licenceEnSus");
        modules = Map.copyOf(modules);
    }

    /** Prix d'un module optionnel ; non tarifé : gratuit. */
    public Montant prixDe(CodeModule module) {
        return modules.getOrDefault(module, Montant.ZERO);
    }

    /** Même tarif, sans les modules qui ne sont plus optionnels dans l'offre. */
    public TarifOffre restreintA(Set<CodeModule> optionnels) {
        return new TarifOffre(abonnement, licenceEnSus, modules.entrySet().stream().filter(prix -> optionnels.contains(prix.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }
}

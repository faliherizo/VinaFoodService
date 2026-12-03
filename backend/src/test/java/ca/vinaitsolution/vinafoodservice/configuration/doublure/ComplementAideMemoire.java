package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Compléments d'aide en mémoire, même contrat que l'adaptateur JPA (MT-11). */
public final class ComplementAideMemoire implements ComplementAideRepository {

    private record Cle(LocataireId locataire, CleEcran ecran) {
    }

    private final Map<Cle, ComplementAide> complements = new LinkedHashMap<>();

    @Override
    public void enregistrer(ComplementAide complement) {
        complements.put(new Cle(complement.locataire(), complement.cle()), complement);
    }

    @Override
    public Optional<ComplementAide> charger(LocataireId locataire, CleEcran cle) {
        return Optional.ofNullable(complements.get(new Cle(locataire, cle)));
    }

    @Override
    public boolean retirer(LocataireId locataire, CleEcran cle) {
        return complements.remove(new Cle(locataire, cle)) != null;
    }

    @Override
    public int nombre(LocataireId locataire) {
        return (int) complements.keySet().stream().filter(cle -> cle.locataire().equals(locataire)).count();
    }

    @Override
    public List<ComplementAide> lister(LocataireId locataire) {
        return complements.values().stream().filter(complement -> complement.locataire().equals(locataire))
                .sorted(Comparator.comparing(complement -> complement.cle().valeur())).limit(MAXIMUM).toList();
    }
}

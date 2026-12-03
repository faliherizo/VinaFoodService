package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure du code public des tenants (suite de contrat) : codes inscrits, actifs ou suspendus. */
public final class CodesLocatairesFixes implements CodesLocataires {

    private final Map<String, LocataireId> inscrits = new HashMap<>();
    private final Map<String, Boolean> actifs = new HashMap<>();

    public CodesLocatairesFixes inscrire(String code, LocataireId locataire, boolean estActif) {
        inscrits.put(code, locataire);
        actifs.put(code, estActif);
        return this;
    }

    @Override
    public Optional<LocataireId> actifParCode(String code) {
        return Optional.ofNullable(inscrits.get(code)).filter(locataire -> actifs.get(code));
    }

    @Override
    public Optional<String> codeDe(LocataireId locataire) {
        return inscrits.entrySet().stream().filter(entree -> entree.getValue().equals(locataire)).map(Map.Entry::getKey).findFirst();
    }
}

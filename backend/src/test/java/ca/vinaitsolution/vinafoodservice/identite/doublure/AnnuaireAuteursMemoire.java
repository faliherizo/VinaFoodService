package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure de l'annuaire des auteurs ; mêmes garanties que l'adaptateur (suite de contrat), isolation par tenant comprise. */
public final class AnnuaireAuteursMemoire implements AnnuaireAuteurs {

    private final Map<List<Object>, String> noms = new HashMap<>();

    public void inscrire(LocataireId locataire, String sujet, String nomAffiche) {
        noms.put(List.of(locataire, sujet), nomAffiche);
    }

    @Override
    public Optional<String> nomAffiche(LocataireId locataire, Acteur auteur) {
        return Optional.ofNullable(noms.get(List.of(locataire, auteur.sujet())));
    }
}

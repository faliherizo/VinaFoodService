package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Doublure en mémoire des mets offerts au menu approuvé (VF-18) : les recettes inscrites pour un repas d'un tenant. */
public final class MetsOffertsMemoire implements MetsOfferts {

    private final Map<Cle, List<UUID>> menus = new HashMap<>();

    /** Repas d'un tenant. */
    private record Cle(LocataireId locataire, Repas repas) {
    }

    public MetsOffertsMemoire servir(LocataireId locataire, Repas repas, List<UUID> recettes) {
        menus.put(new Cle(locataire, repas), List.copyOf(recettes));
        return this;
    }

    @Override
    public List<UUID> offerts(LocataireId locataire, Repas repas) {
        return menus.getOrDefault(new Cle(locataire, repas), List.of());
    }
}

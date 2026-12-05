package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Stratégie offerte par le logiciel (ADR 0119) : son code, les paramètres qu'elle lit et exige, les bornes de son seuil. */
public record StrategieVue(String code, Set<Parametre> parametres, Set<Parametre> parametresExiges, Optional<BornesSeuil> seuil) {

    public StrategieVue {
        Objects.requireNonNull(code, "code");
        parametres = Set.copyOf(parametres);
        parametresExiges = Set.copyOf(parametresExiges);
        Objects.requireNonNull(seuil, "seuil");
    }
}

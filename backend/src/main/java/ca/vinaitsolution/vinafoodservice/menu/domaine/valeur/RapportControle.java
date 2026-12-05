package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.List;

/** Contrôle d'un cycle par les règles actives du tenant, dans l'ordre (bloquantes d'abord, puis par stratégie). */
public record RapportControle(List<ResultatRegle> resultats) {

    public RapportControle {
        resultats = List.copyOf(resultats);
    }

    /** Au moins une règle bloquante est violée : le cycle ne se soumet pas. */
    public boolean estBloquant() {
        return resultats.stream().anyMatch(ResultatRegle::estBloquant);
    }
}

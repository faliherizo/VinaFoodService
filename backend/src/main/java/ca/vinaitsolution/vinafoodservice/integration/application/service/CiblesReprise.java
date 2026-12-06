package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeReprise;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registre des cibles de reprise publiées par les modules (ADR 0136) : un type de données ne se déclare qu'une fois. Integration
 * n'en nomme aucun ; il reçoit les implémentations que l'assemblage lui donne.
 */
public final class CiblesReprise {

    static final String TYPE_INCONNU = "integration.reprise.type-inconnu";

    private final Map<String, CibleReprise> parType;

    public CiblesReprise(List<CibleReprise> cibles) {
        this.parType = cibles.stream().collect(Collectors.toUnmodifiableMap(cible -> cible.gabarit().type(), Function.identity()));
    }

    /** Gabarits de tous les types repris, dans leur rang d'affichage. */
    public List<GabaritRepriseVue> gabarits() {
        return parType.values().stream().map(CibleReprise::gabarit).sorted(Comparator.comparingInt(GabaritRepriseVue::rang)).toList();
    }

    public Optional<CibleReprise> cible(String type) {
        return Optional.ofNullable(parType.get(type));
    }

    /** @throws ValidationEchouee sur le champ {@code type} si aucun module ne reprend ce type */
    public CibleReprise exiger(TypeReprise type) {
        return cible(type.code()).orElseThrow(() -> ValidationEchouee.surLeChamp("type", TYPE_INCONNU));
    }
}

package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stratégies du coût par convive offertes par le logiciel (VF-89, ADR 0121, 0204), injectées par la configuration ; la stratégie
 * retenue par le tenant est une donnée, la stratégie elle-même du code (ADR 0005). Les parts égales sont toujours offertes : elles
 * sont la valeur par défaut et le repli d'une stratégie que le logiciel n'offrirait plus.
 */
public final class RegistreCoutConvive {

    private final Map<String, PolitiqueCoutConvive> strategies = new LinkedHashMap<>();

    public RegistreCoutConvive(List<PolitiqueCoutConvive> politiques) {
        politiques.forEach(politique -> {
            if (strategies.putIfAbsent(politique.code(), politique) != null) {
                throw new IllegalArgumentException("Stratégie déclarée deux fois : " + politique.code());
            }
        });
        if (!strategies.containsKey(PolitiqueCoutConvivePartsEgales.CODE)) {
            throw new IllegalArgumentException("Les parts égales doivent être offertes");
        }
    }

    /** Stratégies offertes, dans l'ordre déclaré. */
    public List<PolitiqueCoutConvive> strategies() {
        return List.copyOf(strategies.values());
    }

    public Optional<PolitiqueCoutConvive> strategie(String code) {
        return Optional.ofNullable(strategies.get(code));
    }

    /** La stratégie de ce code ; les parts égales si le logiciel ne l'offre pas (repli publié par le code appliqué). */
    public PolitiqueCoutConvive appliquee(String code) {
        return strategie(code).orElseGet(() -> strategies.get(PolitiqueCoutConvivePartsEgales.CODE));
    }
}

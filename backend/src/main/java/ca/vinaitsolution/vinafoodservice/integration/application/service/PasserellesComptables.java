package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registre des stratégies offertes vers le système comptable (VF-27, ADR 0161) : les implémentations de {@link PasserelleComptable}
 * publiées par l'infrastructure, par code de protocole. Le tenant choisit parmi elles.
 */
public class PasserellesComptables {

    private final Map<CodeProtocole, PasserelleComptable> parCode;

    public PasserellesComptables(List<PasserelleComptable> strategies) {
        this.parCode = strategies.stream().collect(Collectors.toUnmodifiableMap(PasserelleComptable::protocole, Function.identity()));
    }

    /** Codes offerts, triés. */
    public List<String> codes() {
        return parCode.keySet().stream().map(CodeProtocole::code).sorted().toList();
    }

    /** @throws ValidationEchouee sur le champ {@code protocole} si aucune stratégie n'a ce code */
    public PasserelleComptable exiger(CodeProtocole protocole) {
        PasserelleComptable strategie = parCode.get(protocole);
        if (strategie == null) {
            throw ValidationEchouee.surLeChamp("protocole", ConnecteursDisponibles.PROTOCOLE_INCONNU);
        }
        return strategie;
    }
}

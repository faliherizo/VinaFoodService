package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsAdministratives;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsConnues;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Catalogue des permissions : celles que chaque module déclare avec ses règles d'accès (ouvert/fermé), et parmi elles les fonctions
 * administratives qu'il marque (ADR 0111). Une permission administrative inconnue du catalogue arrête le démarrage.
 */
@Component
public class PermissionsConnuesAdaptateur implements PermissionsConnues, PermissionsAdministratives {

    private final Set<String> connues;
    private final Set<String> administratives;

    public PermissionsConnuesAdaptateur(List<ReglesAcces> regles) {
        this.connues = reunir(regles, ReglesAcces::permissions);
        this.administratives = reunir(regles, ReglesAcces::permissionsAdministratives);
        if (!connues.containsAll(administratives)) {
            throw new IllegalStateException("Permission administrative absente du catalogue");
        }
    }

    private static Set<String> reunir(List<ReglesAcces> regles, Function<ReglesAcces, Set<String>> declarees) {
        return regles.stream().flatMap(regle -> declarees.apply(regle).stream()).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Set<String> connues() {
        return connues;
    }

    @Override
    public Set<String> administratives() {
        return administratives;
    }
}

package ca.vinaitsolution.vinafoodservice.identite.application.port;

import java.util.Set;

/** Permissions définies par le logiciel, déclarées par chaque module avec ses règles d'accès (ADR 0007, ouvert/fermé). */
public interface PermissionsConnues {

    Set<String> connues();
}

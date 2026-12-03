package ca.vinaitsolution.vinafoodservice.configuration.application.port;

import java.util.Set;

/** Personne de la requête en cours : sujet et permissions effectives résolues côté serveur (MT-07). */
public interface PermissionsCourantes {

    String sujet();

    Set<String> permissions();
}

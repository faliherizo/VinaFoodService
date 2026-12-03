package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Compte de l'application rattaché à une identité externe (module identite, ADR 0036) : jamais par le courriel. */
public interface RattachementIdentite {

    /** Sujet du compte rattaché, sinon vide. Un compte désactivé reste rattaché : il n'a simplement aucune permission (MT-07). */
    Optional<String> sujet(LocataireId locataire, IdentiteExterneVue identite);
}

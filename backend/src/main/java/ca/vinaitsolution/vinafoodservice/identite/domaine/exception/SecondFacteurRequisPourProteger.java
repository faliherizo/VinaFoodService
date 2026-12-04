package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Exiger le second facteur pour l'administration demande une session qui en porte la preuve : elle ne s'enferme pas dehors. */
public class SecondFacteurRequisPourProteger extends RegleMetierViolee {

    public static final String CODE = "identite.protection.second-facteur-requis";

    public SecondFacteurRequisPourProteger() {
        super(CODE);
    }
}

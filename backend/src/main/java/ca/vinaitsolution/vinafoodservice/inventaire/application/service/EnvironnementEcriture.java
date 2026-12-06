package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;

import java.util.Objects;

/** Ce dont toute écriture de l'inventaire a besoin : le verrou du site, le journal, l'horloge et les identifiants. */
public record EnvironnementEcriture(SerialisationInventaire serialisation, EcritureMouvements ecriture, Horloge horloge,
                                    GenerateurIdentifiant identifiants) {

    public EnvironnementEcriture {
        Objects.requireNonNull(serialisation, "serialisation");
        Objects.requireNonNull(ecriture, "ecriture");
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(identifiants, "identifiants");
    }
}

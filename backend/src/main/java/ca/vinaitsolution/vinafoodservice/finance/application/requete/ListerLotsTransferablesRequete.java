package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Lots en stock d'une denrée au site émetteur, que l'envoi d'un transfert peut désigner (VF-58) ; site et denrée exigés. */
public record ListerLotsTransferablesRequete(LocataireId locataire, Optional<UUID> site, Optional<UUID> denree) {

    public ListerLotsTransferablesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(denree, "denree");
    }
}

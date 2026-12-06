package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** Site et sens d'une liste de transferts : envoyés par le site, reçus par lui, ou envoyés et à approuver. */
public record CriteresTransferts(SiteId site, Sens sens) {

    public static final String SENS_INVALIDE = "finance.transfert.sens-invalide";

    /** Les onglets de la maquette 19. */
    public enum Sens {
        ENVOYES,
        RECUS,
        A_APPROUVER;

        /** Envoyés par défaut. @throws ValidationEchouee sur {@code sens} si la saisie ne nomme aucun sens */
        public static Sens depuis(Optional<String> saisie) {
            return saisie.map(texte -> Arrays.stream(values()).filter(sens -> sens.name().equals(texte)).findFirst()
                    .orElseThrow(() -> ValidationEchouee.surLeChamp("sens", SENS_INVALIDE))).orElse(ENVOYES);
        }
    }

    public CriteresTransferts {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(sens, "sens");
    }
}

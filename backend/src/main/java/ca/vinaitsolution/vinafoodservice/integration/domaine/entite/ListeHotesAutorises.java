package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Hôtes que les connecteurs du tenant peuvent appeler (SSRF, ADR 0157) ; version 0 : jamais définis, aucun appel sortant. */
public record ListeHotesAutorises(LocataireId locataire, HotesAutorises hotes, Revision revision) {

    public ListeHotesAutorises {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(hotes, "hotes");
        Objects.requireNonNull(revision, "revision");
    }

    /** Liste d'un tenant qui n'en a jamais défini : vide, version 0. */
    public static ListeHotesAutorises vide(LocataireId locataire) {
        return new ListeHotesAutorises(locataire, HotesAutorises.AUCUN, new Revision(VersionAgregat.INITIALE, Optional.empty(),
                Instant.EPOCH));
    }

    /** Liste remplacée sur la version lue. */
    public ListeHotesAutorises remplacer(HotesAutorises nouveaux, Modification modification) {
        return new ListeHotesAutorises(locataire, nouveaux, revision.succeder(modification));
    }
}

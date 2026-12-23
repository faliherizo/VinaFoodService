package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Journal des accès en mémoire, lu comme l'adaptateur : natures du genre, sujet, tenant, depuis l'instant inclus (ADR 0196). */
public class ActiviteAccesMemoire implements ActiviteAcces {

    private record Entree(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage) {
    }

    private final List<Entree> entrees = new ArrayList<>();

    public void consigner(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage) {
        entrees.add(new Entree(locataire, nature, sujet, horodatage));
    }

    @Override
    public Constat constater(LocataireId locataire, String sujet, ActiviteAccesConsignee.Genre genre, Instant depuis) {
        List<Instant> retenues = entrees.stream().filter(entree -> entree.locataire().equals(locataire))
                .filter(entree -> entree.sujet().filter(sujet::equals).isPresent())
                .filter(entree -> EvenementAcces.natures(genre).contains(entree.nature()))
                .map(Entree::horodatage).filter(horodatage -> !horodatage.isBefore(depuis)).toList();
        return new Constat(retenues.size(), retenues.stream().min(Instant::compareTo));
    }
}

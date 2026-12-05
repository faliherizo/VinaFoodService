package ca.vinaitsolution.vinafoodservice.cout.doublure;

import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import java.util.Comparator;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure du port des bornes ; mêmes garanties que l'adaptateur JPA (suite de contrat) : écrites sur la version courante seulement. */
public final class BornesIntervalleRepositoryMemoire implements BornesIntervalleRepository, BornesLecture {

    /** Clé d'une ligne : tenant et type de plat. */
    private record Cle(LocataireId locataire, TypePlatId typePlat) {
    }

    private final Map<Cle, BornesIntervalle> bornes = new HashMap<>();

    @Override
    public Optional<BornesIntervalle> charger(LocataireId locataire, TypePlatId typePlat) {
        return Optional.ofNullable(bornes.get(new Cle(locataire, typePlat)));
    }

    @Override
    public List<BornesIntervalleVue> toutes(LocataireId locataire) {
        return bornes.values().stream().filter(lues -> lues.locataire().equals(locataire))
                .map(lues -> new BornesIntervalleVue(lues.typePlat().valeur(), lues.bornes().basse(), lues.bornes().haute(),
                        lues.revision().version().numero()))
                .sorted(Comparator.comparing(BornesIntervalleVue::typePlatId)).toList();
    }

    @Override
    public void enregistrer(BornesIntervalle nouvelles, VersionAgregat versionLue) {
        Revision courante = charger(nouvelles.locataire(), nouvelles.typePlat()).map(BornesIntervalle::revision)
                .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
        if (!courante.version().equals(versionLue)) {
            throw courante.concurrente();
        }
        bornes.put(new Cle(nouvelles.locataire(), nouvelles.typePlat()), nouvelles);
    }
}

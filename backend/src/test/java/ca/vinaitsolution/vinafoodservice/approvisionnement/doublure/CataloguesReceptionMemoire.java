package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Lieux de stockage et denrées en mémoire, pour un tenant (contrat partagé avec les ports publiés d'organisation et de catalogue). */
public final class CataloguesReceptionMemoire implements LieuxApprovisionnement, DenreesSubstituables {

    private final LocataireId locataire;
    private final Map<SiteId, List<LieuReceptionVue>> lieux = new LinkedHashMap<>();
    private final List<Denree> denrees = new ArrayList<>();

    /** Denrée répertoriée : identifiant, code, nom, unité principale et activité. */
    private record Denree(UUID id, String code, String nom, UUID unite, boolean estActive) {
    }

    public CataloguesReceptionMemoire(LocataireId locataire) {
        this.locataire = locataire;
    }

    public UUID ranger(SiteId site, String code, String nom) {
        UUID id = UUID.randomUUID();
        lieux.computeIfAbsent(site, cle -> new ArrayList<>()).add(new LieuReceptionVue(id, code, nom));
        return id;
    }

    public UUID repertorier(String code, String nom, UUID unite, boolean estActive) {
        UUID id = UUID.randomUUID();
        denrees.add(new Denree(id, code, nom, unite, estActive));
        return id;
    }

    @Override
    public List<LieuReceptionVue> lieux(LocataireId demande, SiteId site) {
        return demande.equals(locataire) ? List.copyOf(lieux.getOrDefault(site, List.of())) : List.of();
    }

    @Override
    public Map<DenreeId, ConversionsDenree> rechercher(LocataireId demande, String texte) {
        Map<DenreeId, ConversionsDenree> trouvees = new LinkedHashMap<>();
        if (!demande.equals(locataire)) {
            return trouvees;
        }
        String cherche = texte.toLowerCase(Locale.ROOT);
        denrees.stream().filter(Denree::estActive).filter(denree -> denree.nom().toLowerCase(Locale.ROOT).contains(cherche)
                        || denree.code().toLowerCase(Locale.ROOT).contains(cherche)).sorted(Comparator.comparing(Denree::nom))
                .limit(PROPOSITIONS_MAX).forEach(denree -> trouvees.put(new DenreeId(denree.id()),
                        new ConversionsDenree(denree.nom(), new UniteId(denree.unite()), Map.of())));
        return trouvees;
    }
}

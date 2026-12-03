package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure en mémoire de l'annuaire du tenant, des correspondances, des plages internes et des attributions « annuaire ». */
public final class AnnuaireMemoire implements ParametresAnnuaireRepository, CorrespondanceGroupeRepository, PlageReseauRepository,
        AttributionAnnuaireRepository {

    private final Map<LocataireId, ParametresAnnuaire> parametres = new HashMap<>();
    private final Map<CorrespondanceGroupeId, CorrespondanceGroupe> correspondances = new LinkedHashMap<>();
    private final Map<PlageReseauId, PlageReseauInterne> plages = new LinkedHashMap<>();
    private final Map<List<Object>, Set<RoleId>> attributions = new HashMap<>();

    @Override
    public ParametresAnnuaire charger(LocataireId locataire) {
        ParametresAnnuaire lus = parametres.get(locataire);
        return lus == null ? ParametresAnnuaire.initiaux(locataire)
                : new ParametresAnnuaire(locataire, lus.estActif(), lus.configuration(), lus.revision());
    }

    @Override
    public void enregistrer(ParametresAnnuaire nouveaux, VersionAgregat versionLue) {
        ParametresAnnuaire courants = charger(nouveaux.locataire());
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), nouveaux);
    }

    @Override
    public void ajouter(CorrespondanceGroupe correspondance) {
        boolean existe = correspondances.values().stream().anyMatch(autre -> autre.locataire().equals(correspondance.locataire())
                && autre.role().equals(correspondance.role()) && autre.groupe().valeur().equals(correspondance.groupe().valeur()));
        if (existe) {
            throw new CorrespondanceExistante();
        }
        correspondances.put(correspondance.id(), correspondance);
    }

    @Override
    public boolean retirer(LocataireId locataire, CorrespondanceGroupeId id) {
        CorrespondanceGroupe trouvee = correspondances.get(id);
        return trouvee != null && trouvee.locataire().equals(locataire) && correspondances.remove(id) != null;
    }

    @Override
    public List<CorrespondanceGroupe> correspondances(LocataireId locataire) {
        return correspondances.values().stream().filter(correspondance -> correspondance.locataire().equals(locataire))
                .sorted(Comparator.comparing(correspondance -> correspondance.groupe().valeur())).limit(CorrespondanceGroupeRepository.PLAFOND)
                .toList();
    }

    @Override
    public void ajouter(PlageReseauInterne plage) {
        boolean existe = plages.values().stream().anyMatch(autre -> autre.locataire().equals(plage.locataire())
                && autre.plage().equals(plage.plage()));
        if (existe) {
            throw new PlageExistante();
        }
        plages.put(plage.id(), plage);
    }

    @Override
    public boolean retirer(LocataireId locataire, PlageReseauId id) {
        PlageReseauInterne trouvee = plages.get(id);
        return trouvee != null && trouvee.locataire().equals(locataire) && plages.remove(id) != null;
    }

    @Override
    public List<PlageReseauInterne> plages(LocataireId locataire) {
        return plages.values().stream().filter(plage -> plage.locataire().equals(locataire))
                .sorted(Comparator.comparing(plage -> plage.plage().texte())).limit(PlageReseauRepository.PLAFOND).toList();
    }

    @Override
    public Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles) {
        Set<RoleId> anciens = attributions.getOrDefault(List.of(locataire, utilisateur), Set.of());
        attributions.put(List.of(locataire, utilisateur), new HashSet<>(roles));
        return anciens.stream().filter(role -> !roles.contains(role)).collect(Collectors.toUnmodifiableSet());
    }

    /** Rôles donnés par l'annuaire à cet utilisateur (assertions des essais). */
    public Set<RoleId> rolesAnnuaire(LocataireId locataire, UtilisateurId utilisateur) {
        return Set.copyOf(attributions.getOrDefault(List.of(locataire, utilisateur), Set.of()));
    }
}

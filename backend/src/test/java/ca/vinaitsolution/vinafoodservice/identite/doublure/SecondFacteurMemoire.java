package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Doublure en mémoire des seconds facteurs, codes de secours et défis (ADR 0045). */
public final class SecondFacteurMemoire implements SecondFacteurRepository, DefiSecondFacteurRepository {

    private final Map<List<Object>, SecondFacteur> facteurs = new HashMap<>();
    private final Map<List<Object>, Set<String>> codes = new HashMap<>();
    private final Map<List<Object>, DefiSecondFacteur> defis = new HashMap<>();

    @Override
    public Optional<SecondFacteur> charger(LocataireId locataire, UtilisateurId utilisateur) {
        return Optional.ofNullable(facteurs.get(List.of(locataire, utilisateur))).map(SecondFacteurMemoire::copie);
    }

    @Override
    public Optional<SecondFacteur> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        return charger(locataire, utilisateur);
    }

    @Override
    public void enregistrer(SecondFacteur facteur) {
        facteurs.put(List.of(facteur.locataire(), facteur.utilisateur()), copie(facteur));
    }

    @Override
    public boolean supprimer(LocataireId locataire, UtilisateurId utilisateur) {
        codes.remove(List.of(locataire, utilisateur));
        return facteurs.remove(List.of(locataire, utilisateur)) != null;
    }

    @Override
    public void remplacerCodesSecours(LocataireId locataire, UtilisateurId utilisateur, Set<String> empreintes) {
        codes.put(List.of(locataire, utilisateur), new HashSet<>(empreintes));
    }

    @Override
    public boolean consommerCodeSecours(LocataireId locataire, UtilisateurId utilisateur, String empreinte) {
        return codes.getOrDefault(List.of(locataire, utilisateur), new HashSet<>()).remove(empreinte);
    }

    @Override
    public long compterCodesSecours(LocataireId locataire, UtilisateurId utilisateur) {
        return codes.getOrDefault(List.of(locataire, utilisateur), Set.of()).size();
    }

    @Override
    public void enregistrer(DefiSecondFacteur defi) {
        defis.put(List.of(defi.locataire(), defi.empreinte()), defi);
    }

    @Override
    public Optional<DefiSecondFacteur> chargerPourModification(LocataireId locataire, String empreinte) {
        return Optional.ofNullable(defis.get(List.of(locataire, empreinte)));
    }

    @Override
    public void supprimer(LocataireId locataire, String empreinte) {
        defis.remove(List.of(locataire, empreinte));
    }

    /** Défis encore en base, tous tenants. */
    public int defisEnCours() {
        return defis.size();
    }

    @Override
    public int supprimerEchus(LocataireId locataire, Instant avant, int limite) {
        List<List<Object>> echus = defis.entrySet().stream().filter(entree -> entree.getValue().locataire().equals(locataire))
                .filter(entree -> entree.getValue().expireLe().isBefore(avant)
                        || entree.getValue().essais() >= DefiSecondFacteur.ESSAIS_MAXIMUM)
                .sorted(java.util.Comparator.comparing(entree -> entree.getValue().expireLe())).limit(limite).map(Map.Entry::getKey)
                .toList();
        echus.forEach(defis::remove);
        return echus.size();
    }

    private static SecondFacteur copie(SecondFacteur facteur) {
        return new SecondFacteur(facteur.locataire(), facteur.utilisateur(), facteur.secret(), facteur.etat());
    }
}

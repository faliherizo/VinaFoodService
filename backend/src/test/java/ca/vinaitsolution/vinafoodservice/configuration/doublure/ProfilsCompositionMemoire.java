package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Profils du tableau de bord en mémoire, même contrat que l'adaptateur JPA (nom et rôles uniques par tenant, version). */
public final class ProfilsCompositionMemoire implements ProfilsCompositionRepository {

    private final Map<ProfilCompositionId, ProfilComposition> profils = new LinkedHashMap<>();

    @Override
    public List<ProfilComposition> tous(LocataireId locataire) {
        return profils.values().stream().filter(profil -> profil.locataire().equals(locataire)).toList();
    }

    @Override
    public Optional<ProfilComposition> charger(LocataireId locataire, ProfilCompositionId profil) {
        return Optional.ofNullable(profils.get(profil)).filter(trouve -> trouve.locataire().equals(locataire));
    }

    @Override
    public void ajouter(ProfilComposition profil) {
        verifierUnicite(profil);
        profils.put(profil.id(), profil);
    }

    @Override
    public void remplacer(ProfilComposition profil) {
        ProfilComposition courant = charger(profil.locataire(), profil.id()).orElseThrow(ProfilCompositionIntrouvable::new);
        if (courant.revision().version().numero() + 1 != profil.revision().version().numero()) {
            throw courant.revision().concurrente();
        }
        verifierUnicite(profil);
        profils.put(profil.id(), profil);
    }

    @Override
    public void retirer(LocataireId locataire, ProfilCompositionId profil) {
        charger(locataire, profil).ifPresent(trouve -> profils.remove(profil));
    }

    private void verifierUnicite(ProfilComposition profil) {
        boolean pris = tous(profil.locataire()).stream().filter(autre -> !autre.id().equals(profil.id())).anyMatch(autre ->
                autre.contenu().nom().toLowerCase(Locale.ROOT).equals(profil.contenu().nom().toLowerCase(Locale.ROOT))
                        || !Collections.disjoint(autre.contenu().roles(), profil.contenu().roles()));
        if (pris) {
            throw new ProfilCompositionEnConflit();
        }
    }
}

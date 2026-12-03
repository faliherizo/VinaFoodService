package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeTypeIdentifiantDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire du port ; mêmes garanties que l'adaptateur JDBC (suite de contrat commune). */
public final class TypeIdentifiantRepositoryMemoire implements TypeIdentifiantRepository {

    private final Map<List<Object>, TypeIdentifiant> types = new HashMap<>();

    @Override
    public void ajouter(TypeIdentifiant type) {
        boolean codePris = types.values().stream().anyMatch(existant -> existant.locataire().equals(type.locataire())
                && existant.definition().code().equals(type.definition().code()));
        if (codePris) {
            throw new CodeTypeIdentifiantDejaUtilise();
        }
        types.put(cle(type.locataire(), type.id()), copie(type));
    }

    @Override
    public void mettreAJour(TypeIdentifiant type) {
        types.replace(cle(type.locataire(), type.id()), copie(type));
    }

    @Override
    public Optional<TypeIdentifiant> charger(LocataireId locataire, TypeIdentifiantId id) {
        return Optional.ofNullable(types.get(cle(locataire, id))).map(TypeIdentifiantRepositoryMemoire::copie);
    }

    private static List<Object> cle(LocataireId locataire, TypeIdentifiantId id) {
        return List.of(locataire, id);
    }

    private static TypeIdentifiant copie(TypeIdentifiant type) {
        return new TypeIdentifiant(type.id(), type.locataire(), type.definition(), type.activation());
    }
}

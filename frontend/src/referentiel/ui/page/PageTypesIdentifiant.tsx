import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { useTypesIdentifiant } from "../../application/cas-utilisation/useTypesIdentifiant";
import { libelleDe } from "../../domaine/modele/TypeIdentifiant";

/** Console d'administration du tenant : types d'identifiant des personnes (UI-33). */
export function PageTypesIdentifiant() {
  const { t, i18n } = useTranslation();
  const types = useTypesIdentifiant();
  const liste = useListePaginee(types.data ?? [], (type) => `${type.code} ${libelleDe(type, i18n.language)}`);
  return (
    <main>
      <h1>{t("referentiel.typesIdentifiant.titre")}</h1>
      {types.isPending && <p role="status">{t("commun.chargement")}</p>}
      {types.isError && <AlerteErreur erreur={types.error} />}
      {types.data?.length === 0 && <p>{t("referentiel.typesIdentifiant.aucun")}</p>}
      {types.data !== undefined && types.data.length > 0 && (
        <NavigationListe liste={liste} total={types.data.length}>
        <table>
          <thead>
            <tr>
              <th scope="col">{t("referentiel.typesIdentifiant.code")}</th>
              <th scope="col">{t("referentiel.typesIdentifiant.libelle")}</th>
              <th scope="col">{t("referentiel.typesIdentifiant.sensibilite")}</th>
              <th scope="col">{t("referentiel.typesIdentifiant.etat")}</th>
            </tr>
          </thead>
          <tbody>
            {liste.visibles.map((type) => (
              <tr key={type.id}>
                <td>{type.code}</td>
                <td>{libelleDe(type, i18n.language)}</td>
                <td>{t(`referentiel.sensibilite.${type.sensibilite}`)}</td>
                <td>{t(type.estActif ? "referentiel.typesIdentifiant.actif" : "referentiel.typesIdentifiant.inactif")}</td>
              </tr>
            ))}
          </tbody>
        </table>
        </NavigationListe>
      )}
    </main>
  );
}

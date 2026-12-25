import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { ReferenceMenu, ReferencesMenu, Regle } from "../../domaine/modele/Composition";
import { libelleDe } from "../../domaine/regle/composition";

interface Proprietes {
  readonly regles: readonly Regle[];
  readonly references: ReferencesMenu;
  /** Absent : tableau en lecture (sans `menu.configurer`). */
  readonly onModifier?: ((regle: Regle) => void) | undefined;
}

/** Paramètres d'une règle écrits en phrases, chacun avec ses libellés du tenant ; seuls ceux renseignés sont dits. */
function useParametresEcrits(): (regle: Regle, references: ReferencesMenu) => readonly string[] {
  const { t, i18n } = useTranslation();
  const noms = (liste: readonly ReferenceMenu[], ids: readonly string[]) => formaterListe(ids.map((id) => libelleDe(liste, id, i18n.language)), i18n.language);
  return (regle, references) => {
    const parametres = regle.parametres;
    return [
      ...(parametres.familles.length > 0 ? [t("menu.regles.parametre.familles", { valeurs: noms(references.familles, parametres.familles) })] : []),
      ...parametres.accords.map((accord) => t("menu.regles.parametre.accord", { premiere: libelleDe(references.familles, accord.premiere,
        i18n.language), seconde: libelleDe(references.familles, accord.seconde, i18n.language) })),
      ...(parametres.seuil === null ? [] : [t(`menu.regles.parametre.seuil.${regle.strategie}`, { count: parametres.seuil })]),
      parametres.typesRepas.length === 0 ? t("menu.regles.parametre.tousRepas")
        : t("menu.regles.parametre.typesRepas", { valeurs: noms(references.typesRepas, parametres.typesRepas) }),
      ...(parametres.typesPlat.length > 0 ? [t("menu.regles.parametre.typesPlat", { valeurs: noms(references.typesPlat, parametres.typesPlat) })]
        : []),
    ];
  };
}

/** Règles du tenant : stratégie, paramètres écrits, portée (VF-90), sévérité, activation et « Modifier » nommant la règle (noms accessibles distincts). */
export function TableauRegles({ regles, references, onModifier }: Proprietes) {
  const { t, i18n } = useTranslation();
  const ecrire = useParametresEcrits();
  return (
    <table className="tableau-empile">
      <thead>
        <tr>
          <th scope="col">{t("menu.regles.colonne.strategie")}</th>
          <th scope="col">{t("menu.regles.colonne.parametres")}</th>
          <th scope="col">{t("menu.regles.colonne.portee")}</th>
          <th scope="col">{t("menu.regles.colonne.severite")}</th>
          <th scope="col">{t("menu.regles.colonne.active")}</th>
          {onModifier !== undefined && <th scope="col">{t("menu.regles.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {regles.map((regle, rang) => {
          const nom = t(`menu.strategie.${regle.strategie}.nom`, { defaultValue: regle.strategie });
          return (
            <tr key={regle.id}>
              <td data-libelle={t("menu.regles.colonne.strategie")}>{nom}</td>
              <td data-libelle={t("menu.regles.colonne.parametres")}>
                <ul className="liste-recette">{ecrire(regle, references).map((phrase) => <li key={phrase}>{phrase}</li>)}</ul>
              </td>
              <td data-libelle={t("menu.regles.colonne.portee")}>{regle.typeSiteId === null ? t("menu.regles.tousLesSites")
                : libelleDe(references.typesSite, regle.typeSiteId, i18n.language)}</td>
              <td data-libelle={t("menu.regles.colonne.severite")}>{t(`menu.regles.severite.${regle.severite}`)}</td>
              <td data-libelle={t("menu.regles.colonne.active")}>{regle.estActive ? t("menu.regles.active") : t("menu.regles.inactive")}</td>
              {onModifier !== undefined && (
                <td data-libelle={t("menu.regles.colonne.actions")}>
                  <button type="button" onClick={() => onModifier(regle)}>{t("menu.regles.modifier", { nom, rang: rang + 1 })}</button>
                </td>
              )}
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}

import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { AllergeneDenree, Reference } from "../../domaine/modele/Denree";
import { optionsReferences } from "../../domaine/regle/references";
import { ErreurDeGroupe } from "./ErreurDeGroupe";

/** Préfixe des champs de présence : `allergene:<identifiant>`. */
export const PREFIXE_ALLERGENE = "allergene:";

interface Proprietes {
  readonly references: readonly Reference[];
  readonly allergenes: readonly AllergeneDenree[];
  readonly erreur: unknown;
}

/** Présence de chaque allergène du catalogue désigné (aucune, contient, peut contenir) ; un allergène retiré déjà déclaré reste. */
export function ChoixAllergenes({ references, allergenes, erreur }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const presence = (allergeneId: string) => allergenes.find((allergene) => allergene.allergeneId === allergeneId)?.presence ?? "";
  const options = optionsReferences(references, i18n.language, allergenes.map((allergene) => allergene.allergeneId));
  return (
    <fieldset>
      <legend>{t("catalogue.allergenes.titre")}</legend>
      <ErreurDeGroupe erreur={erreur} champ="allergenes" />
      {options.length === 0 && <p>{t("catalogue.allergenes.aucunCatalogue")}</p>}
      {options.map((option) => (
        <div className="champ" key={option.valeur}>
          <label htmlFor={`${id}-${option.valeur}`}>{option.libelle}</label>
          <select id={`${id}-${option.valeur}`} name={`${PREFIXE_ALLERGENE}${option.valeur}`} defaultValue={presence(option.valeur)}>
            <option value="">{t("catalogue.allergenes.presence.aucune")}</option>
            <option value="CONTIENT">{t("catalogue.allergenes.presence.CONTIENT")}</option>
            <option value="TRACES">{t("catalogue.allergenes.presence.TRACES")}</option>
          </select>
        </div>
      ))}
    </fieldset>
  );
}

/** Allergènes déclarés dans le formulaire : chaque champ de présence non vide. */
export function allergenesSaisis(donnees: FormData): readonly AllergeneDenree[] {
  return [...donnees.entries()].filter(([nom, valeur]) => nom.startsWith(PREFIXE_ALLERGENE) && (valeur === "CONTIENT" || valeur === "TRACES"))
    .map(([nom, valeur]) => ({ allergeneId: nom.slice(PREFIXE_ALLERGENE.length), presence: valeur as AllergeneDenree["presence"] }));
}

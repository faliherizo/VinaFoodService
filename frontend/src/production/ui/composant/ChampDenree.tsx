import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDenreesProduction } from "../../application/cas-utilisation/useProduction";
import type { Denree } from "../../domaine/modele/Production";

interface Proprietes {
  readonly nom: string;
  readonly erreur: unknown;
  readonly choisie: Denree | null;
  readonly onChoisir: (denree: Denree | null) => void;
}

/** Recherche d'une denrée active (deux caractères au moins), puis choix parmi les propositions. */
export function ChampDenree({ nom, erreur, choisie, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [texte, setTexte] = useState("");
  const denrees = useDenreesProduction(texte);
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const proposees = denrees.data ?? [];
  const options = choisie === null || proposees.some((denree) => denree.id === choisie.id) ? proposees : [choisie, ...proposees];
  return (
    <div className="champ">
      <label htmlFor={`${id}-recherche`}>{t("production.denree.rechercher")}</label>
      <p id={`${id}-aide`}>{t("production.denree.aide")}</p>
      <input id={`${id}-recherche`} type="search" value={texte} aria-describedby={`${id}-aide`}
        onChange={(evenement) => setTexte(evenement.target.value)} />
      <label htmlFor={id}>{t("production.denree.libelle")}</label>
      <select id={id} name={nom} value={choisie?.id ?? ""} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`}
        onChange={(evenement) => onChoisir(options.find((denree) => denree.id === evenement.target.value) ?? null)}>
        <option value="">{t("production.denree.choisir", { nombre: proposees.length })}</option>
        {options.map((denree) => <option key={denree.id} value={denree.id}>{denree.nom}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {denrees.isError && <AlerteErreur erreur={denrees.error} />}
    </div>
  );
}

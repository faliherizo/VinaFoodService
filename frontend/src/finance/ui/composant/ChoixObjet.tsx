import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { useDenreesFinance, useMetsFinance } from "../../application/cas-utilisation/useFinance";
import type { NatureTransfert, ObjetTransferable } from "../../domaine/modele/Finance";

interface Proprietes {
  readonly nature: NatureTransfert;
  readonly dejaChoisis: readonly string[];
  readonly onAjouter: (objet: ObjetTransferable) => void;
}

/** Objets proposés : denrées actives trouvées par leur nom, ou mets actifs du bottin ; un objet déjà dans le transfert est écarté. */
function useObjets(nature: NatureTransfert, texte: string): readonly ObjetTransferable[] {
  const denrees = useDenreesFinance(nature === "DENREES" ? texte : "");
  const mets = useMetsFinance(1, nature === "PRODUCTION_CENTRALISEE");
  return (nature === "DENREES" ? denrees.data : mets.data?.elements) ?? [];
}

/** Ajout d'une ligne : recherche d'une denrée (deux caractères au moins) ou choix d'un mets, puis « Ajouter la ligne ». */
export function ChoixObjet({ nature, dejaChoisis, onAjouter }: Proprietes) {
  const { t } = useTranslation();
  const idTexte = useId();
  const idObjet = useId();
  const [texte, setTexte] = useState("");
  const [objetId, setObjetId] = useState("");
  const proposes = useObjets(nature, texte).filter((objet) => !dejaChoisis.includes(objet.id));
  const choisi = proposes.find((objet) => objet.id === objetId);
  const ajouter = choisi === undefined ? undefined : () => {
    onAjouter(choisi);
    setObjetId("");
  };
  return (
    <fieldset className="choix-objet">
      <legend>{t("finance.nouveau.ajoutLigne")}</legend>
      {nature === "DENREES" && (
        <div className="champ">
          <label htmlFor={idTexte}>{t("finance.nouveau.rechercheDenree")}</label>
          <input id={idTexte} type="search" value={texte} onChange={(evenement) => setTexte(evenement.currentTarget.value)}
            aria-describedby={`${idTexte}-aide`} />
          <p id={`${idTexte}-aide`} className="aide">{t("finance.nouveau.aideRecherche")}</p>
        </div>
      )}
      <div className="champ">
        <label htmlFor={idObjet}>{t(nature === "DENREES" ? "finance.nouveau.denree" : "finance.nouveau.mets")}</label>
        <select id={idObjet} value={objetId} onChange={(evenement) => setObjetId(evenement.currentTarget.value)}>
          <option value="">{t("finance.nouveau.choisirObjet")}</option>
          {proposes.map((objet) => <option key={objet.id} value={objet.id}>{objet.nom}</option>)}
        </select>
      </div>
      <button type="button" onClick={ajouter} disabled={ajouter === undefined}>{t("finance.nouveau.ajouter")}</button>
    </fieldset>
  );
}

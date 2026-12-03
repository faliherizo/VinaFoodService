import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDefinirTableauDeBord } from "../../application/cas-utilisation/useConfiguration";
import type { TableauDeBord } from "../../domaine/modele/Session";

interface Proprietes {
  readonly tableau: TableauDeBord;
  readonly onEnregistre: () => void;
}

function deplacer(liste: readonly string[], rang: number, ecart: number): string[] {
  const copie = [...liste];
  copie.splice(rang + ecart, 0, ...copie.splice(rang, 1));
  return copie;
}

/** Indicateurs retenus (cases à cocher) et ordre d'affichage (monter, descendre), soumis ensemble. */
export function CompositionTableau({ tableau, onEnregistre }: Proprietes) {
  const { t } = useTranslation();
  const definir = useDefinirTableauDeBord();
  const [retenus, setRetenus] = useState<string[]>([...tableau.indicateurs]);
  const autres = tableau.disponibles.filter((nom) => !retenus.includes(nom));
  const basculer = (nom: string) => { setRetenus(retenus.includes(nom) ? retenus.filter((r) => r !== nom) : [...retenus, nom]); };
  return (
    <section aria-labelledby="titre-composition">
      <h2 id="titre-composition">{t("configuration.tableau.composition")}</h2>
      <p>{tableau.estParDefaut ? t("configuration.tableau.parDefaut") : t("configuration.tableau.propre")}</p>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <ol className="composition">
        {retenus.map((nom, rang) => (
          <li key={nom}>
            <label className="case"><input type="checkbox" checked onChange={() => { basculer(nom); }} />{t(`configuration.indicateur.${nom}`)}</label>
            <div className="actions">
              <button type="button" disabled={rang === 0} onClick={() => { setRetenus(deplacer(retenus, rang, -1)); }}>
                {t("configuration.tableau.monter", { nom: t(`configuration.indicateur.${nom}`) })}
              </button>
              <button type="button" disabled={rang === retenus.length - 1} onClick={() => { setRetenus(deplacer(retenus, rang, 1)); }}>
                {t("configuration.tableau.descendre", { nom: t(`configuration.indicateur.${nom}`) })}
              </button>
            </div>
          </li>
        ))}
      </ol>
      {autres.map((nom) => (
        <label key={nom} className="case"><input type="checkbox" checked={false} onChange={() => { basculer(nom); }} />
          {t(`configuration.indicateur.${nom}`)}</label>
      ))}
      <button type="button" className="principal" disabled={definir.isPending} onClick={() => { definir.mutate(retenus, { onSuccess: onEnregistre }); }}>
        {t("configuration.tableau.enregistrer")}
      </button>
    </section>
  );
}

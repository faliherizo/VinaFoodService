import { useId, useState, type ReactNode, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { VersionRecette } from "../../domaine/modele/Recette";
import { formaterDecimal, formaterFacteur } from "../../domaine/regle/formatage";
import { lirePortions } from "../../domaine/regle/versions";

interface Proprietes {
  readonly version: VersionRecette;
  /** Vrai une fois des portions demandées et la version recalculée reçue : les quantités sont alors annoncées. */
  readonly estRecalculee: boolean;
  readonly onAppliquer: (portions: number) => void;
  /** Coût du lot au site des coûts (VF-88), pour qui détient `cout.lire`. */
  readonly coutLot?: ReactNode;
}

/**
 * Mise à l'échelle (CA-14, EF-05) : les portions à produire (1 à 100 000) relancent la lecture de la version ; le facteur est
 * affiché et les quantités recalculées sont annoncées (`role="status"`, poli).
 */
export function MiseALEchelle({ version, estRecalculee, onAppliquer, coutLot }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const [estInvalide, setEstInvalide] = useState(false);
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const portions = lirePortions(valeurDuChamp(new FormData(evenement.currentTarget), "portions"));
    setEstInvalide(portions === null);
    if (portions !== null) onAppliquer(portions);
  };
  const facteur = formaterFacteur(version.echelle.facteur, i18n.language);
  const portions = formaterNombre(version.echelle.portions, i18n.language);
  return (
    <section aria-labelledby="titre-echelle" className="carte-echelle">
      <h2 id="titre-echelle">{t("recette.echelle.titre")}</h2>
      <p>{t("recette.echelle.base", { portions: formaterNombre(version.portionsBase, i18n.language),
        rendement: formaterDecimal(version.rendement, i18n.language) })}</p>
      <form onSubmit={appliquer} noValidate className="formulaire-echelle">
        <div className="champ">
          <label htmlFor={id}>{t("recette.echelle.portions")}</label>
          <p id={`${id}-aide`}>{t("recette.echelle.aidePortions")}</p>
          <input id={id} name="portions" inputMode="numeric" defaultValue={String(version.echelle.portions)} aria-invalid={estInvalide}
            aria-describedby={estInvalide ? `${id}-aide ${id}-erreur` : `${id}-aide`} />
          {estInvalide && <p id={`${id}-erreur`} className="erreur-champ">{t("recette.echelle.invalide")}</p>}
        </div>
        <div className="actions"><button type="submit">{t("recette.echelle.appliquer")}</button></div>
      </form>
      <p className="facteur-echelle">{t("recette.echelle.facteur", { facteur })}</p>
      {coutLot}
      <p role="status">{estRecalculee ? t("recette.echelle.annonce", { portions, facteur }) : ""}</p>
    </section>
  );
}

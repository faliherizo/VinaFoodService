import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { FiltresCatalogue, Reference } from "../../domaine/modele/Denree";

interface Proprietes {
  readonly filtres: FiltresCatalogue;
  readonly categories: readonly Reference[];
  readonly allergenes: readonly Reference[];
  readonly onAppliquer: (filtres: FiltresCatalogue) => void;
}

function nombreDeFiltres(filtres: FiltresCatalogue): number {
  return [filtres.recherche.trim() !== "", filtres.categorieId !== "", filtres.allergeneId !== "", filtres.inclureRetirees].filter(Boolean).length;
}

function lire(formulaire: HTMLFormElement): FiltresCatalogue {
  const donnees = new FormData(formulaire);
  return { recherche: valeurDuChamp(donnees, "recherche"), categorieId: valeurDuChamp(donnees, "categorieId"),
    allergeneId: valeurDuChamp(donnees, "allergeneId"),
    inclureRetirees: donnees.get("inclureRetirees") !== null };
}

/**
 * Filtres combinables de la liste, appliqués par le serveur (maquette 04, annotation 1) ; repliables, leur nombre est dans le résumé.
 * Les listes ne proposent que les valeurs de référence (un filtre sur une valeur retirée reste possible).
 */
export function FiltresDenrees({ filtres, categories, allergenes, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAppliquer(lire(evenement.currentTarget));
  };
  const options = (references: readonly Reference[]) => references.map((reference) => (
    <option key={reference.id} value={reference.id}>{libelleTraduit(reference.libelles, i18n.language, reference.code)}</option>));
  return (
    <details className="filtres-affines" open>
      <summary>{t("catalogue.filtres.resume", { count: nombreDeFiltres(filtres) })}</summary>
      <form role="search" aria-label={t("catalogue.filtres.libelle")} onSubmit={appliquer} className="filtres-catalogue">
        <div className="champ">
          <label htmlFor={`${id}-recherche`}>{t("catalogue.filtres.recherche")}</label>
          <input id={`${id}-recherche`} name="recherche" type="search" defaultValue={filtres.recherche} />
        </div>
        <div className="champ">
          <label htmlFor={`${id}-categorie`}>{t("catalogue.filtres.categorie")}</label>
          <select id={`${id}-categorie`} name="categorieId" defaultValue={filtres.categorieId}>
            <option value="">{t("catalogue.filtres.toutes")}</option>
            {options(categories)}
          </select>
        </div>
        <div className="champ">
          <label htmlFor={`${id}-allergene`}>{t("catalogue.filtres.allergene")}</label>
          <select id={`${id}-allergene`} name="allergeneId" defaultValue={filtres.allergeneId}>
            <option value="">{t("catalogue.filtres.tous")}</option>
            {options(allergenes)}
          </select>
        </div>
        <label className="case">
          <input type="checkbox" name="inclureRetirees" defaultChecked={filtres.inclureRetirees} />
          {t("catalogue.filtres.inclureRetirees")}
        </label>
        <div className="actions"><button type="submit">{t("catalogue.filtres.rechercher")}</button></div>
      </form>
    </details>
  );
}

import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ETATS_RECETTE, type FiltresBottin, type References } from "../../domaine/modele/Recette";
import { filtresDeParametres, nombreDeFiltres } from "../../domaine/regle/filtres";
import { optionsReferences, type OptionReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly filtres: FiltresBottin;
  readonly references: References;
  readonly onAppliquer: (filtres: FiltresBottin) => void;
}

interface ProprietesChoix {
  readonly libelle: string;
  readonly nom: keyof FiltresBottin;
  readonly valeur: string;
  /** Libellé de l'option vide : aucun filtre. */
  readonly tous: string;
  readonly options: readonly OptionReference[];
}

/** Liste de choix d'un filtre, libellée ; l'option vide n'applique aucun filtre. */
function ChoixFiltre({ libelle, nom, valeur, tous, options }: ProprietesChoix) {
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} name={nom} defaultValue={valeur}>
        <option value="">{tous}</option>
        {options.map((option) => <option key={option.valeur} value={option.valeur}>{option.libelle}</option>)}
      </select>
    </div>
  );
}

function lire(formulaire: HTMLFormElement): FiltresBottin {
  const donnees = new FormData(formulaire);
  return filtresDeParametres((cle) => valeurDuChamp(donnees, cle));
}

/** Filtres combinables du bottin (CA-11), appliqués par le serveur ; repliables, leur nombre est dans le résumé. */
export function FiltresRecettes({ filtres, references, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAppliquer(lire(evenement.currentTarget));
  };
  const etats = ETATS_RECETTE.map((etat) => ({ valeur: etat, libelle: t(`recette.etatFiltre.${etat}`) }));
  return (
    <details className="filtres-affines" open>
      <summary>{t("recette.filtres.resume", { count: nombreDeFiltres(filtres) })}</summary>
      <form role="search" aria-label={t("recette.filtres.libelle")} onSubmit={appliquer} className="filtres-catalogue">
        <div className="champ">
          <label htmlFor={`${id}-recherche`}>{t("recette.filtres.recherche")}</label>
          <input id={`${id}-recherche`} name="recherche" type="search" defaultValue={filtres.recherche} />
        </div>
        <ChoixFiltre libelle={t("recette.filtres.typePlat")} nom="typePlatId" valeur={filtres.typePlatId} tous={t("recette.filtres.tous")}
          options={optionsReferences(references.typesPlat, i18n.language, [filtres.typePlatId])} />
        <ChoixFiltre libelle={t("recette.filtres.allergeneExclu")} nom="allergeneExcluId" valeur={filtres.allergeneExcluId}
          tous={t("recette.filtres.aucun")} options={optionsReferences(references.allergenes, i18n.language, [filtres.allergeneExcluId])} />
        <ChoixFiltre libelle={t("recette.filtres.etat")} nom="etat" valeur={filtres.etat} tous={t("recette.filtres.tous")} options={etats} />
        <div className="actions"><button type="submit">{t("recette.filtres.rechercher")}</button></div>
      </form>
    </details>
  );
}

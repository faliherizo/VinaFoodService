import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { CriteresSaisies } from "../../domaine/modele/Saisies";
import { cleNature, NATURES_SAISIE } from "../../domaine/regle/saisies";

interface Proprietes {
  readonly criteres: CriteresSaisies;
  readonly erreur: unknown;
  readonly onFiltrer: (criteres: CriteresSaisies) => void;
}

/** Filtres du journal des saisies (EF-62) : nature, donnée (clé reçue d'une anomalie), période. */
export function FiltresSaisies({ criteres, erreur, onFiltrer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onFiltrer({ nature: valeurDuChamp(donnees, "nature"), objet: valeurDuChamp(donnees, "objet").trim(), debut: valeurDuChamp(donnees, "debut"),
      fin: valeurDuChamp(donnees, "fin") });
  };
  return (
    <form onSubmit={filtrer} noValidate aria-label={t("audit.saisies.filtres")} className="filtres" key={Object.values(criteres).join("|")}>
      <div className="champ">
        <label htmlFor={id}>{t("audit.saisies.nature")}</label>
        <select id={id} name="nature" defaultValue={criteres.nature}>
          <option value="">{t("audit.saisies.toutesLesNatures")}</option>
          {NATURES_SAISIE.map((nature) => <option key={nature} value={nature}>{t(`audit.saisies.natures.${cleNature(nature)}`)}</option>)}
        </select>
      </div>
      <ChampFormulaire libelle={t("audit.saisies.objet")} nom="objet" erreur={erreur} aide={t("audit.saisies.objetAide")}
        valeurInitiale={criteres.objet} />
      <ChampFormulaire libelle={t("audit.saisies.debut")} nom="debut" type="date" erreur={erreur} valeurInitiale={criteres.debut} />
      <ChampFormulaire libelle={t("audit.saisies.fin")} nom="fin" type="date" erreur={erreur} valeurInitiale={criteres.fin} />
      <div className="actions"><button type="submit">{t("audit.saisies.filtrer")}</button></div>
    </form>
  );
}

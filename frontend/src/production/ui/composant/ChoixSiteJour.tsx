import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { Site } from "../../domaine/modele/Production";

interface Proprietes {
  readonly sites: readonly Site[];
  readonly siteId: string;
  readonly jour: string;
  readonly onAfficher: (siteId: string, jour: string) => void;
}

/** Site ouvert de la portée et jour affichés ; un jour vide garde le jour courant. */
export function ChoixSiteJour({ sites, siteId, jour, onAfficher }: Proprietes) {
  const { t } = useTranslation();
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onAfficher(valeurDuChamp(donnees, "siteId"), valeurDuChamp(donnees, "jour") || jour);
  };
  const options = sites.filter((site) => site.estActif).map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }));
  return (
    <form onSubmit={afficher} noValidate aria-label={t("production.choix.libelle")} className="filtres">
      <ChampSelection key={`${String(options.length)}-${siteId}`} libelle={t("production.choix.site")} nom="siteId" options={options}
        optionVide={t("production.choix.choisir")} valeurInitiale={siteId} erreur={null} />
      <ChampFormulaire key={jour} libelle={t("production.choix.jour")} nom="jour" type="date" valeurInitiale={jour} erreur={null} />
      <button type="submit">{t("production.choix.afficher")}</button>
    </form>
  );
}

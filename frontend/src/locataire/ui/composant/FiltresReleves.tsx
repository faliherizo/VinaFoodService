import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { CriteresReleves } from "../../domaine/modele/Licences";

interface Proprietes {
  readonly erreur: unknown;
  readonly onFiltrer: (criteres: CriteresReleves) => void;
}

/** Jours consultés de l'historique des licences, inclus ; l'erreur du serveur s'affiche sous le champ fautif (3.3.1). */
export function FiltresReleves({ erreur, onFiltrer }: Proprietes) {
  const { t } = useTranslation();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onFiltrer({ du: valeurDuChamp(donnees, "du"), au: valeurDuChamp(donnees, "au") });
  };
  return (
    <form onSubmit={filtrer} noValidate aria-label={t("licences.filtres")} className="filtres">
      <ChampFormulaire libelle={t("licences.du")} nom="du" type="date" erreur={erreur} />
      <ChampFormulaire libelle={t("licences.au")} nom="au" type="date" erreur={erreur} />
      <button type="submit">{t("licences.afficher")}</button>
    </form>
  );
}

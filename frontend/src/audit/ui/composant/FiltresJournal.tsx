import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { CriteresJournal } from "../../domaine/modele/Journal";

interface Proprietes {
  readonly erreur: unknown;
  readonly onFiltrer: (criteres: CriteresJournal) => void;
}

/** Filtres du journal (MT-05, règle 4) : famille, acteur, période d'au plus 366 jours. */
export function FiltresJournal({ erreur, onFiltrer }: Proprietes) {
  const { t } = useTranslation();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onFiltrer({ famille: valeurDuChamp(donnees, "famille"), acteur: valeurDuChamp(donnees, "acteur"), debut: valeurDuChamp(donnees, "debut"),
      fin: valeurDuChamp(donnees, "fin") });
  };
  return (
    <form onSubmit={filtrer} noValidate aria-label={t("audit.journal.filtres")}>
      <ChampFormulaire libelle={t("audit.journal.famille")} nom="famille" erreur={erreur} aide={t("audit.journal.familleAide")} />
      <ChampFormulaire libelle={t("audit.journal.acteur")} nom="acteur" erreur={erreur} />
      <ChampFormulaire libelle={t("audit.journal.debut")} nom="debut" type="date" erreur={erreur} />
      <ChampFormulaire libelle={t("audit.journal.fin")} nom="fin" type="date" erreur={erreur} />
      <button type="submit">{t("audit.journal.filtrer")}</button>
    </form>
  );
}

import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { CriteresConsultations } from "../../domaine/modele/Preuves";

interface Proprietes {
  readonly erreur: unknown;
  readonly onFiltrer: (criteres: CriteresConsultations) => void;
}

/** Filtres du journal des consultations (MT-09 c, règle 1) : acteur, période d'au plus 366 jours. */
export function FiltresConsultations({ erreur, onFiltrer }: Proprietes) {
  const { t } = useTranslation();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onFiltrer({ acteur: valeurDuChamp(donnees, "acteur"), debut: valeurDuChamp(donnees, "debut"), fin: valeurDuChamp(donnees, "fin") });
  };
  return (
    <form onSubmit={filtrer} noValidate aria-label={t("audit.consultations.filtres")}>
      <ChampFormulaire libelle={t("audit.journal.acteur")} nom="acteur" erreur={erreur} />
      <ChampFormulaire libelle={t("audit.journal.debut")} nom="debut" type="date" erreur={erreur} />
      <ChampFormulaire libelle={t("audit.journal.fin")} nom="fin" type="date" erreur={erreur} />
      <button type="submit">{t("audit.journal.filtrer")}</button>
    </form>
  );
}

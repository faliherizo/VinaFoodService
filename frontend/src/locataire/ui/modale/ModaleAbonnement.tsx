import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useOffres } from "../../application/cas-utilisation/useLecturesPlateforme";

interface Proprietes {
  readonly offreActuelle: string | undefined;
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onAttribuer: (offre: string | null) => void;
  readonly onFermer: () => void;
}

/**
 * Attribution d'une offre (MT-10 b, règle 3, UI-56) : les modules hors socle et hors modules inclus seront désactivés ; refusée si
 * le tenant a plus d'utilisateurs actifs que le plafond de l'offre.
 */
export function ModaleAbonnement({ offreActuelle, erreur, enCours, onAttribuer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const offres = useOffres();
  const attribuer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const offre = valeurDuChamp(new FormData(evenement.currentTarget), "offre");
    onAttribuer(offre === "" ? null : offre);
  };
  return (
    <ModaleDialogue titre={t("plateforme.abonnement.attribuer")} onFermer={onFermer}>
      <p>{t("plateforme.abonnement.avertissement")}</p>
      {offres.isError && <AlerteErreur erreur={offres.error} />}
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      {offres.data !== undefined && (
        <form onSubmit={attribuer} noValidate>
          <ChampSelection libelle={t("plateforme.abonnement.offre")} nom="offre" erreur={erreur} optionVide={t("plateforme.abonnement.choisir")}
            valeurInitiale={offreActuelle ?? ""} options={offres.data.map((offre) => ({ valeur: offre.id, libelle: `${offre.nom} (${offre.code})` }))} />
          <div className="actions">
            <button type="submit" className="principal" disabled={enCours}>{t("plateforme.abonnement.attribuer")}</button>
            <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
          </div>
        </form>
      )}
    </ModaleDialogue>
  );
}

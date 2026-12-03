import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirDestinataires } from "../../application/cas-utilisation/useNotifications";
import { adressesSaisies, type Destinataires } from "../../domaine/modele/Notification";
import { ChampAdresses } from "./ChampAdresses";

interface Proprietes {
  readonly designes: Destinataires;
}

/** Adresses désignées par type de notification (MT-08 a, règle 1), enregistrées ensemble. */
export function DestinatairesNotification({ designes }: Proprietes) {
  const { t } = useTranslation();
  const definir = useDefinirDestinataires();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    definir.mutate(Object.fromEntries(designes.types.map((type) => [type, adressesSaisies(valeurDuChamp(formulaire, type))])));
  };
  return (
    <section aria-labelledby="titre-destinataires">
      <h2 id="titre-destinataires">{t("notification.destinataires")}</h2>
      <p>{t("notification.contenu")}</p>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <form aria-labelledby="titre-destinataires" onSubmit={enregistrer} noValidate>
        {designes.types.map((type) => (
          <ChampAdresses key={type} type={type} adresses={designes.destinataires[type] ?? []} erreur={definir.error} />
        ))}
        <button type="submit" className="principal" disabled={definir.isPending}>{t("notification.enregistrer")}</button>
      </form>
      {definir.isSuccess && <p role="status">{t("notification.enregistres")}</p>}
    </section>
  );
}

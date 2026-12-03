import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirSeuils } from "../../application/cas-utilisation/useIncident";
import type { Seuils } from "../../domaine/modele/Incident";

/** Nombre saisi ; une saisie vide ou non entière devient 0, refusé par le serveur sur son champ. */
const entier = (texte: string) => (Number.isInteger(Number(texte)) && texte.trim() !== "" ? Number(texte) : 0);

/** Seuils de détection d'accès anormal (ST-12 a, règle 1) : ceux du tenant, ou à défaut ceux de la plateforme. */
export function SeuilsDetection({ seuils }: { readonly seuils: Seuils }) {
  const { t } = useTranslation();
  const definir = useDefinirSeuils();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definir.mutate({ seuil: entier(valeurDuChamp(donnees, "seuil")), fenetreMinutes: entier(valeurDuChamp(donnees, "fenetreMinutes")) });
  };
  return (
    <section aria-labelledby="titre-seuils">
      <h2 id="titre-seuils">{t("incident.seuils.titre")}</h2>
      <p>{t(seuils.estParDefaut ? "incident.seuils.plateforme" : "incident.seuils.propres")}</p>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <form aria-labelledby="titre-seuils" onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("incident.seuils.seuil")} nom="seuil" erreur={definir.error} valeurInitiale={String(seuils.seuil)}
          aide={t("incident.seuils.aideSeuil")} />
        <ChampFormulaire libelle={t("incident.seuils.fenetre")} nom="fenetreMinutes" erreur={definir.error}
          valeurInitiale={String(seuils.fenetreMinutes)} aide={t("incident.seuils.aideFenetre")} />
        <button type="submit" className="principal" disabled={definir.isPending}>{t("incident.seuils.enregistrer")}</button>
      </form>
      {definir.isSuccess && <p role="status">{t("incident.seuils.enregistres")}</p>}
    </section>
  );
}

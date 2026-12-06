import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import {
  useCycleSynchronisation, useEtatSynchronisation, useSynchroniser,
} from "../../application/cas-utilisation/useSynchronisation";
import { useFileSynchronisation } from "../../application/cas-utilisation/useFileSynchronisation";
import type { Bandeau, EtatSynchronisation } from "../../domaine/modele/Synchronisation";
import { bandeau, formaterInstant } from "../../domaine/regle/synchronisation";

const ECRAN = "/site/synchronisation";

type Traduction = ReturnType<typeof useTranslation>["t"];

/** Repère temporel du bandeau : date des données hors ligne, heure de la dernière synchronisation en ligne. */
function repere(etat: EtatSynchronisation, t: Traduction, langue: string): string {
  if (!etat.estEnLigne) return etat.paquet === null ? ""
    : ` ${t("synchronisation.bandeau.donneesDu", { instant: formaterInstant(etat.paquet.validite.telechargeLe, langue) })}`;
  return etat.derniereSynchronisation === null ? ""
    : ` ${t("synchronisation.bandeau.derniere", { instant: formaterInstant(etat.derniereSynchronisation, langue) })}`;
}

function texte(etat: EtatSynchronisation, resume: Bandeau, t: Traduction, langue: string): string {
  const attente = t("synchronisation.bandeau.enAttente", { count: resume.enAttente });
  switch (resume.genre) {
    case "expire": return t("synchronisation.bandeau.expire");
    case "synchronisation": return t("synchronisation.bandeau.enCours", { faites: resume.faites, total: resume.total });
    case "conflit": return `${t("synchronisation.bandeau.conflit", { count: resume.conflits })} ${attente}`;
    case "hors-ligne": return `${t("synchronisation.bandeau.horsLigne")} ${attente}${repere(etat, t, langue)}`;
    default: return `${t("synchronisation.bandeau.enLigne")} ${attente}${repere(etat, t, langue)}`;
  }
}

function Action({ resume }: { readonly resume: Bandeau }) {
  const { t } = useTranslation();
  const synchronisation = useSynchroniser();
  if (resume.genre === "synchronisation") return null;
  if (resume.genre === "conflit" || resume.genre === "expire") {
    return <Link className="bouton" to={ECRAN}>{t(`synchronisation.bandeau.action.${resume.genre}`)}</Link>;
  }
  return (
    <button type="button" disabled={synchronisation.isPending} onClick={() => { synchronisation.mutate(); }}>
      {t(resume.genre === "hors-ligne" ? "synchronisation.bandeau.action.reessayer" : "synchronisation.bandeau.action.synchroniser")}
    </button>
  );
}

/**
 * Indicateur global (maquette 16) : dans le flux sous le bandeau principal, jamais fixe ; ses changements sont annoncés
 * (`aria-live="polite"`) ; le genre est écrit, jamais porté par la seule couleur. Il ouvre la file de la session.
 */
export function BandeauSynchronisation() {
  const { t, i18n } = useTranslation();
  useCycleSynchronisation();
  const etat = useEtatSynchronisation();
  const file = useFileSynchronisation();
  if (!etat.estChargee) return null;
  const resume = bandeau(etat, file.maintenant());
  return (
    <section className={`bandeau-synchronisation bandeau-synchronisation-${resume.genre}`} aria-live="polite"
      aria-label={t("synchronisation.bandeau.region")}>
      <p>{texte(etat, resume, t, i18n.language)}</p>
      <Action resume={resume} />
    </section>
  );
}

import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useReferencesComposition } from "../../application/cas-utilisation/useComposition";
import { useRecommandations } from "../../application/cas-utilisation/useRecommandations";
import type { ReferenceMenu } from "../../domaine/modele/Composition";
import type { DemandeRecommandations, Proposition, Recommandations } from "../../domaine/modele/Recommandation";
import { CarteProposition } from "./CarteProposition";
import { FiltresPropositions } from "./FiltresPropositions";
import { ListeFacteursRecommandation } from "./ListeFacteursRecommandation";
import { ReemploisIntrouvables } from "./ReemploisIntrouvables";
import { TableauDecisions } from "./TableauDecisions";

export interface ProprietesPropositions {
  readonly demande: DemandeRecommandations;
  /** `menu.ecrire` : accepter et refuser (le serveur refuse de toute façon). */
  readonly peutDecider: boolean;
  /** Dernière décision enregistrée, annoncée et rendue au focus. */
  readonly annonce: string;
  readonly onDemande: (demande: DemandeRecommandations) => void;
  readonly onDecidee: (annonce: string) => void;
  readonly onRefuser: (proposition: Proposition, titre: string, commande: HTMLElement, recommandations: Recommandations) => void;
}

interface ProprietesResultat extends ProprietesPropositions {
  readonly recommandations: Recommandations;
  readonly typesRepas: readonly ReferenceMenu[];
}

/** Propositions de la stratégie, surplus sans réemploi et facteurs de l'analyse ; « Aucune recommandation » sans proposition. */
function ResultatPropositions({ recommandations, typesRepas, ...proprietes }: ProprietesResultat) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <p>{t("menu.recommandation.periode", { etat: t(`menu.etat.${recommandations.etat}`), version: recommandations.version,
        du: formaterDateCivile(recommandations.du, i18n.language), au: formaterDateCivile(recommandations.au, i18n.language) })}</p>
      {recommandations.facteurs.length > 0 && (
        <>
          <h3>{t("menu.recommandation.facteursAnalyse")}</h3>
          <ListeFacteursRecommandation facteurs={recommandations.facteurs} t={t} langue={i18n.language} />
        </>
      )}
      {recommandations.propositions.length === 0 ? <p>{t("menu.recommandation.aucune")}</p> : (
        <div className="grille-propositions">
          {recommandations.propositions.map((proposition) => (
            <CarteProposition key={proposition.cle} proposition={proposition} recommandations={recommandations} demande={proprietes.demande}
              typesRepas={typesRepas} peutDecider={proprietes.peutDecider} onDecidee={proprietes.onDecidee}
              onRefuser={(choisie, titre, commande) => proprietes.onRefuser(choisie, titre, commande, recommandations)} />
          ))}
        </div>
      )}
      <ReemploisIntrouvables introuvables={recommandations.introuvables} />
    </>
  );
}

/** États de la lecture : aucun cycle choisi, chargement, erreur annoncée, ou propositions. */
function EtatPropositions(proprietes: ProprietesPropositions & { readonly lecture: ReturnType<typeof useRecommandations> }) {
  const { t } = useTranslation();
  const { lecture, ...propositions } = proprietes;
  const typesRepas = useReferencesComposition().data?.typesRepas ?? [];
  if (propositions.demande.cycleId === "") return <p>{t("menu.recommandation.choisir")}</p>;
  if (lecture.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (lecture.isError) return <AlerteErreur erreur={lecture.error} />;
  return (
    <>
      <ResultatPropositions {...propositions} recommandations={lecture.data} typesRepas={typesRepas} />
      <section aria-labelledby="titre-decisions">
        <h3 id="titre-decisions">{t("menu.recommandation.decisions.titre")}</h3>
        <TableauDecisions cycleId={propositions.demande.cycleId} recommandations={lecture.data} typesRepas={typesRepas} />
      </section>
    </>
  );
}

/**
 * Carte « Propositions » des recommandations (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104, maquette 10) : choix du cycle et de la
 * stratégie, une carte par proposition expliquée par ses facteurs, surplus sans réemploi, puis les décisions enregistrées.
 */
export function CartePropositions(proprietes: ProprietesPropositions) {
  const { t } = useTranslation();
  const { demande, annonce } = proprietes;
  const titre = useRef<HTMLHeadingElement>(null);
  const lecture = useRecommandations(demande);
  useEffect(() => {
    if (annonce !== "") titre.current?.focus();
  }, [annonce]);
  return (
    <section aria-labelledby="titre-propositions" className="carte-propositions">
      <h2 id="titre-propositions" ref={titre} tabIndex={-1}>{t("menu.recommandation.titre")}</h2>
      <FiltresPropositions demande={demande} strategies={lecture.data?.strategies ?? [demande.strategie]} erreur={lecture.error}
        onAfficher={proprietes.onDemande} />
      <p role="status">{annonce}</p>
      <EtatPropositions {...proprietes} lecture={lecture} />
    </section>
  );
}

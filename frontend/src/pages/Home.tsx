import { Link } from 'react-router-dom'
import { ArrowRight, BadgeCheck, Check, ClipboardList, FileSignature, FolderSearch, GraduationCap, Send } from 'lucide-react'
import { api } from '../lib/api'
import { useFetch, useReveal, useTitle } from '../lib/hooks'
import type { Projet, References, StatsPubliques } from '../lib/types'
import { ProjetCard } from './Catalogue'
import { StampLabel } from '../components/ui'

const FALLBACK = ['Spring Boot', 'React', 'UI/UX', 'Python', 'Oracle', 'API REST', 'Android / iOS', 'SQL', 'Git', 'Docker']

export default function Home() {
  useTitle('Accueil')
  const stats = useFetch(() => api.get<StatsPubliques>('/public/stats'))
  const refs = useFetch(() => api.get<References>('/public/references'))
  const projets = useFetch(() => api.get<Projet[]>('/public/projets'))
  useReveal()

  const skills = refs.data?.competences.length ? refs.data.competences.map(c => c.libelle) : FALLBACK
  const ouverts = (projets.data ?? []).filter(p => p.ouvert).slice(0, 3)

  return (
    <>
      {/* ---------- Hero : photo en arrière-plan, dégradé encre pour la lisibilité ---------- */}
      <section className="hero2">
        <div className="container hero2-in">
          <div className="eyebrow" style={{ marginBottom: 22 }}>● Sessions de stage · Janvier &amp; Juin</div>
          <h1 aria-label="Ton stage, bien cadré.">
            <span className="hw" style={{ ['--i' as string]: 0 }} aria-hidden>Ton</span>{' '}
            <span className="hw" style={{ ['--i' as string]: 1 }} aria-hidden>stage,</span>{' '}
            <em className="hw-em" aria-hidden>bien cadré.</em>
          </h1>
          <p className="lead">DevTec accueille chaque année des dizaines de stagiaires. Choisis un projet, dépose ton dossier en deux minutes et suis ton parcours jusqu’à la convention signée.</p>
          <div className="row-wrap mt">
            <Link to="/catalogue" className="btn btn-signal">Explorer les stages <ArrowRight size={17} /></Link>
            <a href="#parcours" className="btn btn-ghost-light">Comment ça marche</a>
          </div>

          <div className="glass-stats">
            <div className="glass"><b>{stats.data?.projetsOuverts ?? '–'}</b><span>projets ouverts</span></div>
            <div className="glass"><b>{stats.data?.mentors ?? '–'}</b><span>mentors</span></div>
            <div className="glass"><b>{stats.data?.competences ?? '–'}</b><span>compétences</span></div>
          </div>

          <div className="hero2-art" aria-hidden>
            <div className="dossier float" data-tab="Session Janvier 2027" style={{ ['--rot' as string]: '3deg', transform: 'rotate(3deg)', background: '#fff', color: 'var(--ink)' }}>
              <div className="eyebrow" style={{ color: 'var(--muted)' }}>Projet de stage</div>
              <h3>Application mobile</h3>
              <div className="row-wrap"><span className="tag tag-signal">Android / iOS</span><span className="tag">UI/UX</span><span className="tag">API REST</span></div>
              <div className="row between"><span className="small muted">Mentor · Ahmed</span><StampLabel label="Retenue" tone="moss" anim /></div>
            </div>
            <div className="ticket float" style={{ position: 'absolute', left: -26, bottom: -22, ['--rot' as string]: '-5deg', animationDelay: '-2s' }}>03-6-2026</div>
          </div>
        </div>
      </section>

      <div className="marquee" aria-hidden>
        <div className="marquee-track">{[...skills, ...skills, ...skills, ...skills].map((s, i) => <span key={i}>{s}</span>)}</div>
      </div>

      {/* ---------- Une plateforme, trois profils : photo d'équipe ---------- */}
      <section className="container" style={{ marginTop: 96 }}>
        <div className="grid reveal" style={{ gridTemplateColumns: 'minmax(0,1fr) minmax(0,1fr)', gap: 56, alignItems: 'center' }}>
          <div className="photo-wrap" data-tab="Équipe DevTec">
            <figure className="photo-frame"><img src="/img/equipe.jpg" alt="Une équipe de développeurs au travail autour d’une table" loading="lazy" /></figure>
          </div>
          <div>
            <div className="eyebrow">Pour tous les profils</div>
            <h2 style={{ fontSize: 'clamp(30px,4vw,48px)', margin: '8px 0 26px' }}>Une plateforme, trois façons de travailler ensemble.</h2>
            <div className="col" style={{ gap: 18 }}>
              <div className="feat"><span className="feat-ico"><Send size={20} /></span><div><b>Candidats</b><p className="muted small">Postule sans créer de compte, tant que le délai court. Tu reçois un email si ton dossier est retenu.</p></div></div>
              <div className="feat"><span className="feat-ico" style={{ background: 'var(--moss-soft)', color: 'var(--moss)' }}><GraduationCap size={20} /></span><div><b>Mentors</b><p className="muted small">Suis chaque stagiaire tâche par tâche, gère les objectifs du projet et évalue chaque semaine.</p></div></div>
              <div className="feat"><span className="feat-ico" style={{ background: 'var(--signal-soft)', color: 'var(--signal)' }}><ClipboardList size={20} /></span><div><b>Service RH</b><p className="muted small">Candidatures classées automatiquement, conventions numérotées et imprimées en deux exemplaires.</p></div></div>
            </div>
          </div>
        </div>
      </section>

      <section className="container" id="parcours" style={{ marginTop: 96 }}>
        <div className="eyebrow">Le parcours</div>
        <h2 style={{ fontSize: 'clamp(30px,4vw,48px)', margin: '8px 0 28px' }}>Quatre étapes, zéro paperasse perdue.</h2>
        <div className="journey reveal">
          <div><FolderSearch size={26} /><h4>Choisis un projet</h4><p className="muted small">Objectifs, tâches, compétences requises et mentor : tout est dans la fiche du projet.</p></div>
          <div><Send size={26} /><h4>Dépose ton dossier</h4><p className="muted small">Un formulaire simple, tant que le délai de réception n’est pas atteint.</p></div>
          <div><BadgeCheck size={26} /><h4>Le RH examine</h4><p className="muted small">Tes candidatures sont classées automatiquement selon ton niveau et tes compétences.</p></div>
          <div><FileSignature size={26} /><h4>Convention &amp; départ</h4><p className="muted small">Un email d’acceptation, puis ta convention en deux exemplaires, signée le premier jour.</p></div>
        </div>
      </section>

      {/* ---------- Bandeau sombre : conventions, signatures, accès par rôle ---------- */}
      <section className="band">
        <div className="container band-in">
          <div style={{ maxWidth: 560 }}>
            <div className="eyebrow" style={{ color: 'rgba(244,240,230,.6)' }}>Conventions &amp; accès sécurisés</div>
            <h2 style={{ fontSize: 'clamp(30px,4vw,50px)', margin: '10px 0 22px' }}>Tout est cadré, de la candidature à la dernière évaluation.</h2>
            <ul className="band-list">
              <li><Check size={18} />Numéro de convention unique, ex. <span className="ticket" style={{ padding: '2px 10px' }}>03-6-2026</span></li>
              <li><Check size={18} />Signature du directeur, puis du mentor et du stagiaire le premier jour</li>
              <li><Check size={18} />Un espace dédié par rôle : RH, mentor, administrateur</li>
            </ul>
            <div className="row-wrap mt"><Link to="/connexion" className="btn btn-signal">Accéder à mon espace <ArrowRight size={17} /></Link></div>
          </div>
        </div>
      </section>

      {ouverts.length > 0 && (
        <section className="container" style={{ marginTop: 90 }}>
          <div className="row between" style={{ alignItems: 'flex-end' }}>
            <div><div className="eyebrow">À la une</div><h2 style={{ fontSize: 'clamp(28px,3.4vw,40px)', marginTop: 6 }}>Ils recrutent maintenant</h2></div>
            <Link to="/catalogue" className="link">Tout le catalogue →</Link>
          </div>
          <div className="grid g3" style={{ marginTop: 12 }}>{ouverts.map(p => <ProjetCard key={p.id} p={p} />)}</div>
        </section>
      )}
    </>
  )
}

import { createContext, useCallback, useContext, useEffect, useRef, useState, type ButtonHTMLAttributes, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { AlertTriangle, CheckCircle2, Inbox, XCircle } from 'lucide-react'
import type { StatutCandidature, StatutConvention } from '../lib/types'
import { STATUT_CAND, STATUT_CONV, colorFor, initials } from '../lib/utils'

/* ---------- Marque : logo DevTec (SVG / PNG dans /public/brand) ---------- */
export function LogoMark({ size = 38, light = false }: { size?: number; light?: boolean }) {
  return <img src={light ? '/brand/devtec-mark-light.svg' : '/brand/devtec-mark.svg'} width={size} height={size} alt="DevTec" style={{ display: 'block' }} />
}
/** Logo complet (emblème + nom + « Gestion des stages »). `light` : version claire pour fonds sombres. */
export function Logo({ to = '/', light = false, height = 44 }: { to?: string; light?: boolean; height?: number }) {
  return (
    <Link to={to} aria-label="DevTec · Gestion des stages" style={{ display: 'inline-flex' }}>
      <img src={light ? '/brand/devtec-logo-light.svg' : '/brand/devtec-logo.svg'} height={height} width={Math.round(height * 445 / 128)} alt="DevTec · Gestion des stages" style={{ display: 'block' }} />
    </Link>
  )
}

/* ---------- Boutons ---------- */
type BtnProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'signal' | 'ghost' | 'danger'; sm?: boolean; loading?: boolean; block?: boolean; icon?: boolean }
export function Button({ variant = 'primary', sm, loading, block, icon, className = '', children, disabled, ...rest }: BtnProps) {
  const cls = ['btn', `btn-${variant}`, sm && 'btn-sm', icon && 'btn-icon', block && 'btn-block', className].filter(Boolean).join(' ')
  return (
    <button className={cls} disabled={disabled || loading} {...rest}>
      {loading ? <span className="spinner" style={{ width: 16, height: 16, borderWidth: 2 }} /> : children}
    </button>
  )
}

/* ---------- Tampons ---------- */
export function StampLabel({ label, tone, large, anim }: { label: string; tone: string; large?: boolean; anim?: boolean }) {
  return <span className={`stamp stamp-${tone} ${large ? 'stamp-lg' : ''} ${anim ? 'stamp-anim' : ''}`}>{label}</span>
}
export function Stamp({ statut, large, anim }: { statut: StatutCandidature; large?: boolean; anim?: boolean }) {
  const s = STATUT_CAND[statut]
  return <StampLabel label={s.label} tone={s.tone} large={large} anim={anim} />
}
export function ConvStamp({ statut, large }: { statut: StatutConvention; large?: boolean }) {
  const s = STATUT_CONV[statut]
  return <StampLabel label={s.label} tone={s.tone} large={large} />
}

/* ---------- Score ---------- */
export function ScoreRing({ value, size = 46, stroke = 5 }: { value: number; size?: number; stroke?: number }) {
  const r = (size - stroke) / 2
  const c = 2 * Math.PI * r
  const color = value >= 70 ? 'var(--moss)' : value >= 40 ? 'var(--amber)' : 'var(--brick)'
  return (
    <span className="score-ring" style={{ width: size, height: size, ['--fs' as string]: `${Math.round(size * 0.36)}px` }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)' }}>
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--paper-2)" strokeWidth={stroke} />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round"
          strokeDasharray={c} strokeDashoffset={c - (c * Math.max(0, Math.min(100, value))) / 100} style={{ transition: 'stroke-dashoffset .8s cubic-bezier(.2,.8,.2,1)' }} />
      </svg>
      <b>{value}</b>
    </span>
  )
}

export function Avatar({ prenom, nom, large }: { prenom: string; nom: string; large?: boolean }) {
  return <span className={`avatar ${large ? 'avatar-lg' : ''}`} style={{ ['--c' as string]: colorFor(prenom + nom) }}>{initials(prenom, nom)}</span>
}

export function Dots({ value, max = 5 }: { value: number; max?: number }) {
  return <span className="dots" title={`Poids ${value}/${max}`}>{Array.from({ length: max }, (_, i) => <i key={i} className={i < value ? 'on' : ''} />)}</span>
}

/* ---------- Mise en page ---------- */
export function PageHead({ title, sub, children }: { title: ReactNode; sub?: ReactNode; children?: ReactNode }) {
  return (
    <div className="page-head">
      <div><h1>{title}</h1>{sub && <p>{sub}</p>}</div>
      {children && <div className="row-wrap">{children}</div>}
    </div>
  )
}
export function Field({ label, error, hint, children }: { label: string; error?: string; hint?: string; children: ReactNode }) {
  return (
    <div className="field">
      <label>{label}</label>
      {children}
      {error ? <span className="err-msg">{error}</span> : hint ? <span className="hint">{hint}</span> : null}
    </div>
  )
}
export function Empty({ title, children, icon }: { title: string; children?: ReactNode; icon?: ReactNode }) {
  return (
    <div className="empty">
      <div className="ico">{icon ?? <Inbox size={28} />}</div>
      <h3 style={{ fontSize: 20, marginBottom: 6 }}>{title}</h3>
      <div className="muted">{children}</div>
    </div>
  )
}
export function Loader({ label = 'Chargement…' }: { label?: string }) {
  return <div className="empty"><span className="spinner" /><div className="muted mt-s">{label}</div></div>
}
export function ErrorNotice({ message, retry }: { message: string; retry?: () => void }) {
  return (
    <div className="notice bad">
      <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
      <div className="grow">{message}</div>
      {retry && <Button variant="ghost" sm onClick={retry}>Réessayer</Button>}
    </div>
  )
}
export function Notice({ tone = '', children, icon }: { tone?: '' | 'warn' | 'bad' | 'ok'; children: ReactNode; icon?: ReactNode }) {
  return <div className={`notice ${tone}`}>{icon}<div className="grow">{children}</div></div>
}
export function DataState<T>({ s, children }: { s: { data: T | null; loading: boolean; error: string | null; reload: () => void }; children: (d: T) => ReactNode }) {
  if (s.error && !s.data) return <ErrorNotice message={s.error} retry={s.reload} />
  if (!s.data) return <Loader />
  return <>{children(s.data)}</>
}

/* ---------- Modale ---------- */
export function Modal({ title, onClose, children, wide }: { title: string; onClose: () => void; children: ReactNode; wide?: boolean }) {
  useEffect(() => {
    const h = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', h)
    return () => window.removeEventListener('keydown', h)
  }, [onClose])
  return (
    <div className="modal-bg" onMouseDown={e => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? 'wide' : ''}`} role="dialog" aria-modal>
        <h3>{title}</h3>
        {children}
      </div>
    </div>
  )
}

/* ---------- Toasts + confirmation ---------- */
interface UiCtx {
  toast: (msg: string, kind?: 'ok' | 'bad') => void
  confirm: (o: { title: string; message: ReactNode; confirmLabel?: string; danger?: boolean }) => Promise<boolean>
}
const Ui = createContext<UiCtx>(null as never)
export const useUi = () => useContext(Ui)

export function UiProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<{ id: number; msg: string; kind: 'ok' | 'bad' }[]>([])
  const [dlg, setDlg] = useState<null | { title: string; message: ReactNode; confirmLabel?: string; danger?: boolean }>(null)
  const resolver = useRef<(v: boolean) => void>(() => {})
  const seq = useRef(0)

  const toast = useCallback((msg: string, kind: 'ok' | 'bad' = 'ok') => {
    const id = ++seq.current
    setToasts(t => [...t, { id, msg, kind }])
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), 4200)
  }, [])
  const confirm = useCallback<UiCtx['confirm']>(o => new Promise(res => { resolver.current = res; setDlg(o) }), [])
  const close = (v: boolean) => { setDlg(null); resolver.current(v) }

  return (
    <Ui.Provider value={{ toast, confirm }}>
      {children}
      <div className="toasts">
        {toasts.map(t => (
          <div key={t.id} className={`toast ${t.kind === 'bad' ? 'bad' : ''}`}>
            {t.kind === 'bad' ? <XCircle size={18} color="#ff8a80" /> : <CheckCircle2 size={18} color="#7ee0b0" />}{t.msg}
          </div>
        ))}
      </div>
      {dlg && (
        <Modal title={dlg.title} onClose={() => close(false)}>
          <div className="muted" style={{ marginBottom: 22 }}>{dlg.message}</div>
          <div className="row" style={{ justifyContent: 'flex-end' }}>
            <Button variant="ghost" onClick={() => close(false)}>Annuler</Button>
            <Button variant={dlg.danger ? 'danger' : 'primary'} onClick={() => close(true)}>{dlg.confirmLabel ?? 'Confirmer'}</Button>
          </div>
        </Modal>
      )}
    </Ui.Provider>
  )
}

import { Component, createContext, useCallback, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Inbox, X } from 'lucide-react';
import { api } from '../api';
import type { Count, Job } from '../types';

type Ask = { message: string; done: (ok: boolean) => void };
const Ctx = createContext<{ toast: (m: string, bad?: boolean) => void; confirm: (m: string) => Promise<boolean> }>(null!);
export const useUi = () => useContext(Ctx);

export function UiProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<{ id: number; text: string; bad: boolean }[]>([]);
  const [ask, setAsk] = useState<Ask | null>(null);
  const toast = useCallback((text: string, bad = false) => {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t, { id, text, bad }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4500);
  }, []);
  const confirm = useCallback((message: string) => new Promise<boolean>((done) => setAsk({ message, done })), []);
  const close = (ok: boolean) => { ask?.done(ok); setAsk(null); };
  return (
    <Ctx.Provider value={{ toast, confirm }}>
      {children}
      <div className="toasts" aria-live="polite">{toasts.map((t) => <div key={t.id} className={`toast ${t.bad ? 'bad' : ''}`}>{t.text}</div>)}</div>
      {ask && (
        <Modal title="Please confirm" onClose={() => close(false)}>
          <p>{ask.message}</p>
          <div className="row end"><button onClick={() => close(false)}>Cancel</button><button className="primary" autoFocus onClick={() => close(true)}>Confirm</button></div>
        </Modal>
      )}
    </Ctx.Provider>
  );
}

export function Modal({ title, onClose, children, wide }: { title: string; onClose: () => void; children: ReactNode; wide?: boolean }) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', key);
    return () => window.removeEventListener('keydown', key);
  }, [onClose]);
  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? 'wide' : ''}`} role="dialog" aria-modal="true" aria-label={title}>
        <div className="row between"><h2>{title}</h2><button className="icon" aria-label="Close" onClick={onClose}><X size={18} /></button></div>
        {children}
      </div>
    </div>
  );
}

export class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false };
  static getDerivedStateFromError() { return { failed: true }; }
  render() {
    return this.state.failed
      ? <Empty title="This view hit an error" hint="Reload the page to try again."><button onClick={() => location.reload()}>Reload</button></Empty>
      : this.props.children;
  }
}

export function useLoad<T>(path: string | null) {
  const [state, set] = useState<{ data?: T; error?: string; loading: boolean }>({ loading: true });
  const [tick, setTick] = useState(0);
  useEffect(() => {
    if (!path) { set({ loading: false }); return; }
    let live = true;
    set((s) => ({ ...s, loading: true }));
    api<T>(path).then((data) => live && set({ data, loading: false }))
      .catch((e: Error) => live && set({ error: e.message, loading: false }));
    return () => { live = false; };
  }, [path, tick]);
  return { ...state, reload: () => setTick((t) => t + 1) };
}

export const Skeleton = () => <div className="grid cols-4">{[0, 1, 2, 3].map((i) => <div key={i} className="card skeleton" />)}</div>;

export function Empty({ title, hint, children }: { title: string; hint?: string; children?: ReactNode }) {
  return <div className="empty"><Inbox size={30} /><strong>{title}</strong>{hint && <p>{hint}</p>}{children}</div>;
}

export const Score = ({ value }: { value: number }) =>
  <span className={`score ${value >= 70 ? 'good' : value >= 45 ? 'mid' : 'low'}`}>{value}</span>;

export const Badge = ({ value }: { value: string | null }) =>
  <span className={`badge ${value ?? ''}`}>{value ? value.replace('_', ' ').toLowerCase() : 'not assessed'}</span>;

export const Chips = ({ items, tone }: { items: string[]; tone?: string }) =>
  items.length ? <div className="chips">{items.map((s) => <span key={s} className={`chip ${tone ?? ''}`}>{s}</span>)}</div> : <p className="muted">None found</p>;

export function Bars({ data, total }: { data: Count[]; total?: number }) {
  const max = total ?? Math.max(1, ...data.map((d) => d.value));
  if (!data.length) return <p className="muted">No data yet</p>;
  return (
    <ul className="bars">{data.map((d) => (
      <li key={d.label}><span title={d.label}>{d.label}</span><div className="track"><i style={{ width: `${(d.value / (max || 1)) * 100}%` }} /></div><b>{d.value}</b></li>
    ))}</ul>
  );
}

export function JobSelect({ value, onChange, all = true }: { value: number | ''; onChange: (v: number | '') => void; all?: boolean }) {
  const { data } = useLoad<Job[]>('/job-profiles');
  return (
    <select aria-label="Job opening" value={value} onChange={(e) => onChange(e.target.value ? Number(e.target.value) : '')}>
      <option value="">{all ? 'All job openings' : 'Choose a job opening'}</option>
      {data?.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
    </select>
  );
}

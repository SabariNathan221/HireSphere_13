import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { Bell, Moon, Sparkles, Sun } from 'lucide-react';
import { api, session } from './api';
import { ErrorBoundary, Modal, useLoad, useUi } from './components/ui';
import type { Analytics, User } from './types';
import { Overview, Insights } from './pages/Overview';
import Studio from './pages/Studio';
import Candidates from './pages/Candidates';
import Jobs from './pages/Jobs';
import Assistant from './pages/Assistant';

const NAV = [['/', 'Overview'], ['/studio', 'Screening Studio'], ['/candidates', 'Candidates'], ['/jobs', 'Job Openings'], ['/analytics', 'Analytics'], ['/assistant', 'AI Assistant']];

function Auth({ onSignIn }: { onSignIn: (u: User) => void }) {
  const status = useLoad<{ needsSetup: boolean }>('/auth/status');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const setup = status.data?.needsSetup;
  const submit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.currentTarget));
    setBusy(true); setError('');
    try {
      if (setup) await api('/auth/register', 'POST', f);
      const r = await api<{ token: string; user: User }>('/auth/login', 'POST', f);
      session.set(r.token); onSignIn(r.user);
    } catch (err) { setError((err as Error).message); } finally { setBusy(false); }
  };
  return (
    <div className="auth">
      <form className="card stack" onSubmit={submit}>
        <div className="brand"><Sparkles /> Resume Intelligence</div>
        <p className="muted">{setup ? 'Create the administrator account for this installation.' : 'Sign in to your recruiting workspace.'}</p>
        {setup && <label>Full name<input name="fullName" required /></label>}
        <label>Username<input name="username" required minLength={3} autoComplete="username" /></label>
        <label>Password<input name="password" type="password" required minLength={8} autoComplete={setup ? 'new-password' : 'current-password'} /></label>
        {(error || status.error) && <p className="error" role="alert">{error || status.error}</p>}
        <button className="primary" disabled={busy || status.loading}>{busy ? 'Please wait…' : setup ? 'Create account' : 'Sign in'}</button>
      </form>
    </div>
  );
}

function Notifications() {
  const [open, setOpen] = useState(false);
  const { data, reload } = useLoad<Analytics>('/analytics');
  return (
    <div className="menu">
      <button className="icon" aria-label="Notifications" aria-expanded={open} onClick={() => { setOpen(!open); reload(); }}>
        <Bell size={18} />{!!data?.pending && <em>{data.pending}</em>}
      </button>
      {open && (
        <div className="pop">
          <strong>{data?.pending ?? 0} awaiting review</strong>
          {data?.recent.map((c) => <Link key={c.id} to={`/candidates?open=${c.id}`} onClick={() => setOpen(false)}>{c.candidateName}<small>{c.jobProfileTitle} · {new Date(c.createdAt).toLocaleString()}</small></Link>)}
          {data && !data.recent.length && <p className="muted">No screening activity yet.</p>}
        </div>
      )}
    </div>
  );
}

export default function App() {
  const { toast } = useUi();
  const [user, setUser] = useState<User | null>(null);
  const [checking, setChecking] = useState(!!session.get());
  const [theme, setTheme] = useState(document.documentElement.dataset.theme || 'dark');
  const [account, setAccount] = useState(false);
  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    try { localStorage.setItem('theme', theme); } catch { /* not persisted */ }
  }, [theme]);
  useEffect(() => {
    const out = () => setUser(null);
    window.addEventListener('signed-out', out);
    if (session.get()) api<User>('/auth/me').then(setUser).catch(() => {}).finally(() => setChecking(false));
    return () => window.removeEventListener('signed-out', out);
  }, []);
  if (checking) return <div className="auth">Loading…</div>;
  if (!user) return <Auth onSignIn={setUser} />;

  const addUser = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    try { await api('/auth/register', 'POST', Object.fromEntries(new FormData(e.currentTarget))); toast('Recruiter added'); setAccount(false); }
    catch (err) { toast((err as Error).message, true); }
  };
  return (
    <>
      <header className="top">
        <Link to="/" className="brand"><Sparkles size={20} /> Resume Intelligence</Link>
        <nav aria-label="Main">{NAV.map(([to, label]) => <NavLink key={to} to={to} end={to === '/'}>{label}</NavLink>)}</nav>
        <Notifications />
        <button className="icon" aria-label="Switch theme" onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>{theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}</button>
        <button className="avatar" aria-label="User profile" onClick={() => setAccount(true)}>{user.fullName.slice(0, 1).toUpperCase()}</button>
      </header>
      <main>
        <ErrorBoundary>
          <Routes>
            <Route path="/" element={<Overview />} />
            <Route path="/studio" element={<Studio />} />
            <Route path="/candidates" element={<Candidates />} />
            <Route path="/jobs" element={<Jobs />} />
            <Route path="/analytics" element={<Insights />} />
            <Route path="/assistant" element={<Assistant />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </ErrorBoundary>
      </main>
      {account && (
        <Modal title={user.fullName} onClose={() => setAccount(false)}>
          <p className="muted">{user.username} · {user.role.toLowerCase()}</p>
          {user.role === 'ADMIN' && (
            <form className="stack" onSubmit={addUser}>
              <h3>Add a recruiter</h3>
              <input name="fullName" placeholder="Full name" aria-label="Full name" required />
              <input name="username" placeholder="Username" aria-label="Username" required />
              <input name="password" type="password" placeholder="Password (8+ characters)" aria-label="Password" minLength={8} required />
              <button>Add recruiter</button>
            </form>
          )}
          <button onClick={async () => { await api('/auth/logout', 'POST').catch(() => {}); session.set(null); setAccount(false); setUser(null); }}>Sign out</button>
        </Modal>
      )}
    </>
  );
}

import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, downloadCsv } from '../api';
import { Badge, Bars, Chips, Empty, JobSelect, Modal, Score, Skeleton, useLoad, useUi } from '../components/ui';
import type { Candidate, Decision, Event, Page } from '../types';

const exportRows = (list: Candidate[]) => [
  ['Name', 'Email', 'Job', 'Score', 'Eligibility', 'Decision', 'CGPA', 'Experience (months)', 'Matched skills', 'Missing skills', ...(list[0]?.evaluation?.categories.map((c) => c.label) ?? [])],
  ...list.map((c) => [c.candidateName, c.email, c.jobProfileTitle, c.overallScore, c.eligibility, c.decision, c.cgpa, c.experienceMonths, c.matchedRequiredSkills.join('; '), c.missingRequiredSkills.join('; '), ...(c.evaluation?.categories.map((x) => x.score) ?? [])]),
];

const Section = ({ title, children }: { title: string; children: React.ReactNode }) => <section><h3>{title}</h3>{children}</section>;
const Lines = ({ items }: { items: string[] }) => items.length ? <ul>{items.map((x, i) => <li key={i}>{x}</li>)}</ul> : <p className="muted">None found</p>;

function Detail({ id, onClose, onChanged }: { id: number; onClose: () => void; onChanged: () => void }) {
  const { toast, confirm } = useUi();
  const { data: c, error, reload } = useLoad<Candidate>(`/screenings/${id}`);
  const history = useLoad<Event[]>(`/screenings/${id}/history`);
  const [reason, setReason] = useState('');
  const [note, setNote] = useState('');
  const run = async (fn: () => Promise<unknown>, message: string) => {
    try { await fn(); toast(message); reload(); history.reload(); onChanged(); } catch (e) { toast((e as Error).message, true); }
  };
  const p = c?.profile, e = c?.evaluation;
  return (
    <Modal wide title={c?.candidateName ?? 'Candidate'} onClose={onClose}>
      {error && <p className="error">{error}</p>}
      {!c ? <Skeleton /> : (
        <div className="stack">
          <div className="row"><Score value={c.overallScore} /><span>{c.jobProfileTitle}</span><Badge value={c.eligibility} /><Badge value={c.decision} />{e?.skillMatchPercent != null && <span>{e.skillMatchPercent}% required skills</span>}</div>
          <p className="muted">System suggestion: {c.status.toLowerCase()} — the decision is yours. {c.reasons.join(' ')}</p>
          {c.warnings.map((w) => <p className="error" key={w}>{w}</p>)}
          <div className="card stack">
            <input placeholder="Reason for decision" aria-label="Decision reason" maxLength={500} value={reason} onChange={(ev) => setReason(ev.target.value)} />
            <div className="row">{([['SHORTLISTED', 'Shortlist'], ['REVIEW', 'Mark for review'], ['REJECTED', 'Reject']] as [Decision, string][]).map(([d, label]) => (
              <button key={d} disabled={c.decision === d} className={d === 'REJECTED' ? 'danger' : d === 'SHORTLISTED' ? 'primary' : ''}
                onClick={async () => { if (d !== 'REJECTED' || await confirm(`Reject ${c.candidateName}?`)) await run(() => api(`/screenings/${id}/decision`, 'PUT', { decision: d, reason }), 'Decision saved'); }}>{label}</button>))}</div>
          </div>
          {!e && <p className="muted">Screened before multi-factor scoring. Use “Re-screen” on the job opening.</p>}
          {e && (<>
            <Section title="Score breakdown">{e.categories.map((x) => <div className="cat" key={x.key}><div className="row between"><b>{x.label} <small>weight {x.weight}%</small></b><b>{x.score ?? 'n/a'}</b></div><progress max={100} value={x.score ?? 0} /><small>{x.explanation}</small></div>)}</Section>
            {e.checks.length > 0 && <Section title="Mandatory eligibility"><ul>{e.checks.map((k) => <li key={k.requirement}><Badge value={k.result} /> {k.requirement} — {k.detail}</li>)}</ul></Section>}
            <div className="grid cols-2">
              <Section title="Matched skills"><Chips items={[...e.matchedRequired, ...e.matchedPreferred]} tone="ok" /></Section>
              <Section title="Missing skills"><Chips items={[...e.missingRequired, ...e.missingPreferred]} tone="no" /></Section>
              <Section title="Strengths"><Lines items={e.strengths} /></Section>
              <Section title="Improvement areas"><Lines items={e.improvements} /></Section>
            </div>
          </>)}
          {p && (<>
            <Section title="Personal information"><dl>{([['Email', p.email], ['Phone', p.phone], ['Location', p.location], ['LinkedIn', p.linkedin], ['GitHub', p.github], ['Portfolio', p.portfolio], ['CGPA', p.cgpa], ['Percentage', p.percentage]] as [string, unknown][]).map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v == null ? 'Not found' : String(v)}</dd></div>)}</dl>
              <small className="muted">Extraction confidence: {Object.entries(p.confidence).map(([k, v]) => `${k} ${v.toLowerCase().replace('_', ' ')}`).join(', ')}</small></Section>
            <Section title="Education"><Lines items={p.education.map((x) => x.evidence)} /></Section>
            <Section title="Skills">{Object.entries(p.skillGroups).map(([g, s]) => <div key={g}><small>{g}</small><Chips items={s} /></div>)}</Section>
            <Section title="Internship and experience">{p.experience.length ? p.experience.map((x, i) => <div key={i}><b>{[x.title, x.company].filter(Boolean).join(' · ') || 'Role'}</b> <small>{x.duration ?? 'undated'} ({x.months} months){x.internship ? ' · internship' : ''}</small><Lines items={x.details} /><Chips items={x.technologies} /></div>) : <p className="muted">None found</p>}</Section>
            <Section title="Projects">{p.projects.length ? p.projects.map((x, i) => <div key={i}><b>{x.title}</b><Lines items={x.details} /><Chips items={x.technologies} />{x.links.map((l) => <a key={l} href={/^https?:/i.test(l) ? l : `https://${l}`} target="_blank" rel="noreferrer">{l} </a>)}</div>) : <p className="muted">None found</p>}</Section>
            <div className="grid cols-2">
              <Section title="Certifications"><Lines items={p.certifications} /></Section>
              <Section title="Achievements"><Lines items={p.achievements} /></Section>
              <Section title="Languages"><Chips items={p.languages} /></Section>
              <Section title="Soft skills (with evidence)"><Lines items={p.softSkills.map((s) => `${s.name}: “${s.evidence}”`)} /></Section>
            </div>
          </>)}
          <Section title="Notes and history">
            <div className="row"><input className="grow" placeholder="Add a note" aria-label="Note" maxLength={2000} value={note} onChange={(ev) => setNote(ev.target.value)} />
              <button disabled={!note.trim()} onClick={() => run(async () => { await api(`/screenings/${id}/notes`, 'POST', { text: note }); setNote(''); }, 'Note added')}>Add note</button></div>
            <Lines items={[...(history.data?.map((h) => `${new Date(h.createdAt).toLocaleString()} · ${h.author}: ${h.type === 'NOTE' ? h.note : `${h.fromValue} → ${h.toValue}${h.note ? ` (${h.note})` : ''}`}`) ?? []), `${new Date(c.createdAt).toLocaleString()} · screened ${c.fileName ?? ''}`]} />
          </Section>
          <details><summary>Extracted resume text (source evidence)</summary><pre>{c.resumeText}</pre></details>
          <button className="danger" onClick={async () => { if (await confirm('Permanently delete this candidate record?')) try { await api(`/screenings/${id}`, 'DELETE'); toast('Deleted'); onChanged(); onClose(); } catch (x) { toast((x as Error).message, true); } }}>Delete candidate</button>
        </div>
      )}
    </Modal>
  );
}

function Compare({ list, onClose }: { list: Candidate[]; onClose: () => void }) {
  const ranked = [...list].sort((a, b) => b.overallScore - a.overallScore);
  const [best, ...rest] = ranked;
  const score = (c: Candidate, key: string) => c.evaluation?.categories.find((x) => x.key === key)?.score ?? 0;
  const why = (other: Candidate) => best.evaluation?.categories
    .map((c) => ({ label: c.label, points: (((c.score ?? 0) - score(other, c.key)) * c.weight) / 100 }))
    .filter((d) => Math.abs(d.points) >= 1).sort((a, b) => Math.abs(b.points) - Math.abs(a.points)).slice(0, 3)
    .map((d) => `${d.label} ${d.points > 0 ? '+' : ''}${Math.round(d.points)}`).join(', ') || 'no category differs by a point or more';
  const rows: [string, (c: Candidate) => React.ReactNode][] = [
    ['Overall', (c) => <Score value={c.overallScore} />], ['Eligibility', (c) => <Badge value={c.eligibility} />],
    ['Required skills', (c) => c.evaluation?.skillMatchPercent == null ? 'n/a' : `${c.evaluation.skillMatchPercent}%`],
    ['Skills', (c) => <Chips items={c.extractedSkills} />], ['Missing', (c) => <Chips items={c.missingRequiredSkills} tone="no" />],
    ['Unmet mandatory', (c) => c.evaluation?.checks.filter((k) => k.result !== 'PASS').map((k) => `${k.requirement} (${k.result.toLowerCase()})`).join(', ') || 'None'],
    ['Strengths', (c) => <Lines items={c.evaluation?.strengths ?? []} />],
  ];
  return (
    <Modal wide title={`Compare · ${best.jobProfileTitle}`} onClose={onClose}>
      <div className="stack">
        <h3>Ranking</h3>
        <ol>{ranked.map((c) => <li key={c.id}>{c.candidateName}: {c.overallScore}{c.eligibility === 'NOT_ELIGIBLE' ? ' (not eligible)' : ''}</li>)}</ol>
        {rest.map((o) => <p key={o.id}><b>{best.candidateName}</b> vs <b>{o.candidateName}</b> ({best.overallScore - o.overallScore} points): {why(o)}.</p>)}
        <h3>By category</h3>
        <div className="grid cols-2">{best.evaluation?.categories.filter((c) => c.score != null).map((c) => <div key={c.key}><small>{c.label}</small><Bars total={100} data={ranked.map((r) => ({ label: r.candidateName, value: score(r, c.key) }))} /></div>)}</div>
        <div className="scroll"><table><thead><tr><th />{ranked.map((c) => <th key={c.id}>{c.candidateName}</th>)}</tr></thead>
          <tbody>{rows.map(([label, cell]) => <tr key={label}><th>{label}</th>{ranked.map((c) => <td key={c.id}>{cell(c)}</td>)}</tr>)}</tbody></table></div>
        <button onClick={() => downloadCsv('comparison.csv', exportRows(ranked))}>Export comparison CSV</button>
      </div>
    </Modal>
  );
}

export default function Candidates() {
  const { toast } = useUi();
  const [params, setParams] = useSearchParams();
  const open = Number(params.get('open')) || null;
  const [f, setF] = useState({ q: '', skill: '', jobProfileId: '' as number | '', decision: '', eligibility: '', minScore: '', maxScore: '', sort: 'createdAt', page: 0 });
  const [debounced, setDebounced] = useState(f);
  const [picked, setPicked] = useState<Candidate[]>([]);
  const [comparing, setComparing] = useState(false);
  useEffect(() => { const t = setTimeout(() => setDebounced(f), 300); return () => clearTimeout(t); }, [f]);
  const set = (p: Partial<typeof f>) => setF((v) => ({ ...v, page: 0, ...p }));
  const query = (page: number, size: number) => {
    const q = new URLSearchParams({ page: String(page), size: String(size), ascending: String(debounced.sort === 'candidateName') });
    for (const [k, v] of Object.entries(debounced)) if (k !== 'page' && v !== '') q.set(k, String(v));
    return `/screenings?${q}`;
  };
  const { data, error, reload } = useLoad<Page<Candidate>>(query(debounced.page, 10));
  const changed = useCallback(() => { reload(); setPicked([]); }, [reload]);
  const exportAll = async () => {
    try {
      const all: Candidate[] = [];
      for (let page = 0, pages = 1; page < pages; page++) {
        const r = await api<Page<Candidate>>(query(page, 100));
        all.push(...r.content); pages = r.totalPages;
      }
      downloadCsv('candidates.csv', exportRows(all));
    } catch (e) { toast((e as Error).message, true); }
  };
  const toggle = (c: Candidate) => {
    if (picked.some((p) => p.id === c.id)) return setPicked(picked.filter((p) => p.id !== c.id));
    if (picked.length && picked[0].jobProfileId !== c.jobProfileId) return toast('Compare candidates from the same job opening', true);
    if (picked.length === 4) return toast('Compare up to four candidates', true);
    setPicked([...picked, c]);
  };
  return (
    <>
      <div className="hero"><div><h1>Candidates</h1><p className="muted">{data?.totalElements ?? 0} matching records</p></div>
        <div className="row"><button disabled={picked.length < 2} onClick={() => setComparing(true)}>Compare ({picked.length})</button><button disabled={!data?.totalElements} onClick={exportAll}>Export CSV</button></div></div>
      <div className="row filters">
        <input type="search" placeholder="Search name or email" aria-label="Search" value={f.q} onChange={(e) => set({ q: e.target.value })} />
        <input placeholder="Skill, e.g. Java" aria-label="Skill" value={f.skill} onChange={(e) => set({ skill: e.target.value })} />
        <JobSelect value={f.jobProfileId} onChange={(v) => set({ jobProfileId: v })} />
        <select aria-label="Status" value={f.decision} onChange={(e) => set({ decision: e.target.value })}><option value="">Any status</option><option value="PENDING">Pending</option><option value="SHORTLISTED">Shortlisted</option><option value="REVIEW">Review</option><option value="REJECTED">Rejected</option></select>
        <select aria-label="Eligibility" value={f.eligibility} onChange={(e) => set({ eligibility: e.target.value })}><option value="">Any eligibility</option><option value="ELIGIBLE">Eligible</option><option value="UNVERIFIED">Unverified</option><option value="NOT_ELIGIBLE">Not eligible</option></select>
        <input type="number" min={0} max={100} placeholder="Min score" aria-label="Minimum score" value={f.minScore} onChange={(e) => set({ minScore: e.target.value })} />
        <input type="number" min={0} max={100} placeholder="Max score" aria-label="Maximum score" value={f.maxScore} onChange={(e) => set({ maxScore: e.target.value })} />
        <select aria-label="Sort" value={f.sort} onChange={(e) => set({ sort: e.target.value })}><option value="createdAt">Newest</option><option value="overallScore">Highest score</option><option value="experienceMonths">Most experience</option><option value="candidateName">Name</option></select>
      </div>
      {error && <p className="error">{error}</p>}
      {!data ? <Skeleton /> : !data.content.length ? <Empty title="No candidates match" hint="Change the filters or screen more resumes." /> : (
        <div className="card scroll"><table>
          <thead><tr><th /><th>Candidate</th><th>Applied job</th><th>Score</th><th>Eligibility</th><th>Skill match</th><th>Experience</th><th>Education</th><th>Status</th><th>Applied</th></tr></thead>
          <tbody>{data.content.map((c) => (
            <tr key={c.id}>
              <td><input type="checkbox" aria-label={`Select ${c.candidateName}`} checked={picked.some((p) => p.id === c.id)} onChange={() => toggle(c)} /></td>
              <td><button className="link" onClick={() => setParams({ open: String(c.id) })}>{c.candidateName}</button><small>{c.email}</small></td>
              <td>{c.jobProfileTitle}</td><td><Score value={c.overallScore} /></td><td><Badge value={c.eligibility} /></td>
              <td>{c.evaluation?.skillMatchPercent == null ? '—' : `${c.evaluation.skillMatchPercent}%`}</td>
              <td>{c.experienceMonths == null ? '—' : `${c.experienceMonths} mo`}</td>
              <td>{c.profile?.education[0]?.degree ?? '—'}{c.cgpa != null && <small>CGPA {c.cgpa}</small>}</td>
              <td><Badge value={c.decision} /></td><td>{new Date(c.createdAt).toLocaleDateString()}</td>
            </tr>
          ))}</tbody>
        </table></div>
      )}
      {data && data.totalPages > 1 && <div className="row end"><button disabled={f.page === 0} onClick={() => setF({ ...f, page: f.page - 1 })}>Previous</button><span>Page {f.page + 1} of {data.totalPages}</span><button disabled={f.page + 1 >= data.totalPages} onClick={() => setF({ ...f, page: f.page + 1 })}>Next</button></div>}
      {open && <Detail id={open} onClose={() => setParams({})} onChanged={changed} />}
      {comparing && picked.length > 1 && <Compare list={picked} onClose={() => setComparing(false)} />}
    </>
  );
}

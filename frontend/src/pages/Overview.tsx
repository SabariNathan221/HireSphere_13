import { useState } from 'react';
import { Link } from 'react-router-dom';
import { downloadCsv } from '../api';
import { Badge, Bars, Empty, JobSelect, Score, Skeleton, useLoad } from '../components/ui';
import type { Analytics, Candidate, Count, Job } from '../types';

function useAnalytics() {
  const [job, setJob] = useState<number | ''>('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const q = new URLSearchParams();
  if (job) q.set('jobProfileId', String(job));
  if (from) q.set('from', from);
  if (to) q.set('to', to);
  const load = useLoad<Analytics>(`/analytics?${q}`);
  const filters = (
    <div className="row filters">
      <JobSelect value={job} onChange={setJob} />
      <label>From<input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
      <label>To<input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
    </div>
  );
  return { ...load, filters };
}

const Card = ({ title, children }: { title: string; children: React.ReactNode }) => <section className="card"><h3>{title}</h3>{children}</section>;
const Stat = ({ label, value }: { label: string; value: number | string }) => <div className="card stat"><span>{label}</span><strong>{value}</strong></div>;

function Timeline({ data }: { data: Count[] }) {
  if (!data.length) return <p className="muted">No data yet</p>;
  const max = Math.max(...data.map((d) => d.value));
  return <div className="columns">{data.slice(-30).map((d) => <div key={d.label} title={`${d.label}: ${d.value}`}><i style={{ height: `${(d.value / max) * 100}%` }} /><small>{d.label.slice(5)}</small></div>)}</div>;
}

const People = ({ list }: { list: Candidate[] }) => (
  <ul className="people">{list.map((c) => (
    <li key={c.id}><Score value={c.overallScore} /><Link to={`/candidates?open=${c.id}`}>{c.candidateName}<small>{c.jobProfileTitle}</small></Link><Badge value={c.decision} /></li>
  ))}</ul>
);

export function Overview() {
  const { data, error, filters } = useAnalytics();
  const jobs = useLoad<Job[]>('/job-profiles');
  const active = jobs.data?.filter((j) => j.open) ?? [];
  return (
    <>
      <div className="hero"><div><h1>Recruitment overview</h1><p className="muted">Live figures from your screening database.</p></div>{filters}</div>
      {error && <p className="error">{error}</p>}
      {!data ? <Skeleton /> : data.total === 0 ? (
        <Empty title="No candidates in this view" hint="Create a job opening, then upload resumes."><Link className="button primary" to="/studio">Open Screening Studio</Link></Empty>
      ) : (
        <>
          <div className="grid cols-4">
            <Stat label="Candidate applications" value={data.total} />
            <Stat label="Resumes processed" value={data.total} />
            <Stat label="Active job openings" value={active.length} />
            <Stat label="Average match score" value={data.averageScore ?? '—'} />
            <Stat label="Shortlisted" value={data.shortlisted} />
            <Stat label="Rejected" value={data.rejected} />
            <Stat label="Marked for further review" value={data.review} />
            <Stat label="Awaiting review" value={data.pending} />
          </div>
          <div className="grid cols-2">
            <Card title="Recruitment funnel"><Bars data={data.funnel} total={data.total} /></Card>
            <Card title="Score distribution"><Bars data={data.scores} /></Card>
            <Card title="Screening activity over time"><Timeline data={data.timeline} /></Card>
            <Card title="Skill distribution"><Bars data={data.skills} /></Card>
            <Card title="Top matching candidates"><People list={data.top} /></Card>
            <Card title="Recent submissions and activity"><People list={data.recent} /></Card>
            <Card title="Active job openings">{active.length ? <ul className="people">{active.map((j) => <li key={j.id}><Link to="/jobs">{j.title}<small>{j.screeningCount} applications</small></Link></li>)}</ul> : <p className="muted">None open</p>}</Card>
          </div>
        </>
      )}
    </>
  );
}

function SkillGap() {
  const [job, setJob] = useState<number | ''>('');
  const [skill, setSkill] = useState('');
  const jobs = useLoad<Job[]>('/job-profiles');
  const { data } = useLoad<Candidate[]>(job ? `/job-profiles/${job}/ranking` : null);
  const j = jobs.data?.find((x) => x.id === job);
  const needed = j ? [...new Set([...j.requiredSkills, ...(j.requirements.mandatorySkills ?? [])])] : [];
  const columns = j ? [...new Set([...needed, ...j.preferredSkills])] : [];
  const has = (c: Candidate, s: string) => c.extractedSkills.some((x) => x.toLowerCase() === s.toLowerCase());
  const rows = data?.filter((c) => !skill || has(c, skill));
  return (
    <section className="card">
      <div className="row between"><h3>Skill gap analysis</h3><div className="row">
        <JobSelect value={job} onChange={(v) => { setJob(v); setSkill(''); }} all={false} />
        <select aria-label="Has skill" value={skill} onChange={(e) => setSkill(e.target.value)}><option value="">Any skill</option>{columns.map((s) => <option key={s}>{s}</option>)}</select>
      </div></div>
      {!j || !data ? <p className="muted">Choose a job to see coverage.</p> : !columns.length || !data.length ? <p className="muted">This job needs both skills and candidates.</p> : (
        <>
          <h4>Common gaps (candidates missing each skill)</h4>
          <Bars total={data.length} data={columns.map((s) => ({ label: needed.includes(s) ? s : `${s} (preferred)`, value: data.filter((c) => !has(c, s)).length }))} />
          <div className="scroll"><table><thead><tr><th>Candidate</th><th>Coverage</th>{columns.map((s) => <th key={s}>{s}</th>)}</tr></thead>
            <tbody>{rows?.map((c) => <tr key={c.id}><td><Link to={`/candidates?open=${c.id}`}>{c.candidateName}</Link></td><td>{Math.round((columns.filter((s) => has(c, s)).length / columns.length) * 100)}%</td>
              {columns.map((s) => <td key={s} className={has(c, s) ? 'yes' : 'no'}>{has(c, s) ? '✓' : '✕'}</td>)}</tr>)}</tbody></table></div>
        </>
      )}
    </section>
  );
}

export function Insights() {
  const { data, error, filters } = useAnalytics();
  const exportCsv = () => data && downloadCsv('recruitment-summary.csv', [['Section', 'Item', 'Value'],
    ...([['Totals', 'Applications', data.total], ['Totals', 'Average score', data.averageScore], ['Totals', 'Shortlisted', data.shortlisted], ['Totals', 'Rejected', data.rejected]] as (string | number | null)[][]),
    ...(['funnel', 'scores', 'jobs', 'timeline', 'skills', 'missing', 'education', 'experience'] as const).flatMap((k) => data[k].map((c) => [k, c.label, c.value]))]);
  return (
    <>
      <div className="hero"><div><h1>Analytics</h1><p className="muted">Processing, pipeline and skill trends.</p></div>{filters}
        <div className="row no-print"><button onClick={exportCsv} disabled={!data?.total}>Export CSV</button><button onClick={() => window.print()} disabled={!data?.total}>Print report</button></div></div>
      {error && <p className="error">{error}</p>}
      {!data ? <Skeleton /> : data.total === 0 ? <Empty title="Nothing to analyse yet" hint="Analytics appear after resumes are screened." /> : (
        <div className="grid cols-2">
          <Card title="Applications by job"><Bars data={data.jobs} /></Card>
          <Card title="Recruitment funnel"><Bars data={data.funnel} total={data.total} /></Card>
          <Card title="Score distribution"><Bars data={data.scores} /></Card>
          <Card title="Recruiter decisions"><Bars data={[{ label: 'Shortlisted', value: data.shortlisted }, { label: 'Review', value: data.review }, { label: 'Rejected', value: data.rejected }, { label: 'Pending', value: data.pending }]} /></Card>
          <Card title="Screening activity"><Timeline data={data.timeline} /></Card>
          <Card title="Common missing skills"><Bars data={data.missing} /></Card>
          <Card title="Skills"><Bars data={data.skills} /></Card>
          <Card title="Education"><Bars data={data.education} /></Card>
          <Card title="Experience"><Bars data={data.experience} /></Card>
        </div>
      )}
      <SkillGap />
    </>
  );
}

import { useState } from 'react';
import { api } from '../api';
import { Chips, Empty, Modal, Skeleton, useLoad, useUi } from '../components/ui';
import { TagInput } from '../components/TagInput';
import type { Job, JobInput, Requirements } from '../types';

const LABELS: Record<string, string> = { skills: 'Technical skills', projects: 'Projects', experience: 'Experience', jdMatch: 'Description match', education: 'Education', certifications: 'Certifications', achievements: 'Achievements', softSkills: 'Soft skills' };
const PRESETS = {
  FRESHER: { skills: 25, projects: 20, experience: 15, jdMatch: 15, education: 10, certifications: 5, achievements: 5, softSkills: 5 },
  EXPERIENCED: { skills: 30, projects: 15, experience: 30, jdMatch: 15, education: 5, certifications: 3, achievements: 2, softSkills: 0 },
};
const blank: JobInput = {
  title: '', description: '', minCgpa: 0, requiredSkills: [], preferredSkills: [], open: true,
  requirements: { department: null, degrees: [], graduationYears: [], minExperienceMonths: null, experienceLevel: 'FRESHER', preferredCertifications: [], mandatoryCertifications: [], mandatorySkills: [], location: null, employmentType: 'Full-time', cgpaMandatory: false, degreeMandatory: false, graduationYearMandatory: false, experienceMandatory: false, weights: null },
};

function Editor({ job, onClose, onSaved }: { job: Job | null; onClose: () => void; onSaved: () => void }) {
  const { toast } = useUi();
  const [f, setF] = useState<JobInput>(job ?? blank);
  const [busy, setBusy] = useState(false);
  const r = f.requirements;
  const set = (p: Partial<JobInput>) => setF((v) => ({ ...v, ...p }));
  const req = (p: Partial<Requirements>) => setF((v) => ({ ...v, requirements: { ...v.requirements, ...p } }));
  const weights: Record<string, number> = r.weights ?? PRESETS[r.experienceLevel];
  const total = Object.values(weights).reduce((a, b) => a + b, 0);

  const analyze = async () => {
    try {
      const a = await api<{ requiredSkills: string[]; preferredSkills: string[]; degrees: string[]; minExperienceMonths: number | null; minCgpa: number | null; keywords: string[]; mandatoryConditions: string[] }>('/job-analysis', 'POST', { text: f.description });
      const merge = (x: string[], y: string[]) => [...new Set([...x, ...y])];
      setF((v) => ({ ...v, requiredSkills: merge(v.requiredSkills, a.requiredSkills), preferredSkills: merge(v.preferredSkills, a.preferredSkills), minCgpa: a.minCgpa ?? v.minCgpa,
        requirements: { ...v.requirements, degrees: merge(v.requirements.degrees ?? [], a.degrees), minExperienceMonths: a.minExperienceMonths ?? v.requirements.minExperienceMonths } }));
      toast(`Suggestions added. Review before saving.${a.mandatoryConditions.length ? ' Check mandatory wording: ' + a.mandatoryConditions.join(' | ') : ''} Keywords: ${a.keywords.slice(0, 8).join(', ')}`);
    } catch (e) { toast((e as Error).message, true); }
  };
  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api(job ? `/job-profiles/${job.id}` : '/job-profiles', job ? 'PUT' : 'POST', f);
      toast(job ? 'Job saved. Use “Re-screen” to apply changes to existing candidates.' : 'Job created');
      onSaved();
    } catch (err) { toast((err as Error).message, true); setBusy(false); }
  };
  const tags = (id: string, label: string, value: string[] | null, on: (v: string[]) => void) =>
    <label htmlFor={id}>{label}<TagInput id={id} value={value ?? []} onChange={on} placeholder="Type and press Enter" /></label>;
  const gate = (key: 'cgpaMandatory' | 'degreeMandatory' | 'graduationYearMandatory' | 'experienceMandatory', label: string) =>
    <label className="check"><input type="checkbox" checked={r[key]} onChange={(e) => req({ [key]: e.target.checked })} />{label}</label>;

  return (
    <Modal wide title={job ? 'Edit job opening' : 'New job opening'} onClose={onClose}>
      <form className="stack" onSubmit={save}>
        <div className="grid cols-2">
          <label>Job title<input required maxLength={120} value={f.title} onChange={(e) => set({ title: e.target.value })} /></label>
          <label>Department<input value={r.department ?? ''} onChange={(e) => req({ department: e.target.value })} /></label>
          <label>Location<input value={r.location ?? ''} onChange={(e) => req({ location: e.target.value })} /></label>
          <label>Employment type<select value={r.employmentType ?? ''} onChange={(e) => req({ employmentType: e.target.value })}><option>Full-time</option><option>Part-time</option><option>Internship</option><option>Contract</option></select></label>
        </div>
        <label>Job description<textarea rows={6} maxLength={8000} value={f.description ?? ''} onChange={(e) => set({ description: e.target.value })} /></label>
        <button type="button" onClick={analyze} disabled={!f.description?.trim()}>Extract requirements from description</button>
        {tags('req', 'Required skills', f.requiredSkills, (v) => set({ requiredSkills: v }))}
        {tags('pref', 'Preferred skills', f.preferredSkills, (v) => set({ preferredSkills: v }))}
        {tags('must', 'Mandatory skills (eligibility)', r.mandatorySkills, (v) => req({ mandatorySkills: v }))}
        {tags('deg', 'Required degree (any of)', r.degrees, (v) => req({ degrees: v }))}
        {tags('yr', 'Graduation years', (r.graduationYears ?? []).map(String), (v) => req({ graduationYears: v.map(Number).filter((n) => n > 1950 && n < 2100) }))}
        {tags('cert', 'Preferred certifications', r.preferredCertifications, (v) => req({ preferredCertifications: v }))}
        {tags('mcert', 'Mandatory certifications', r.mandatoryCertifications, (v) => req({ mandatoryCertifications: v }))}
        <div className="grid cols-2">
          <label>Minimum CGPA (0 for none)<input type="number" min={0} max={10} step={0.1} required value={f.minCgpa} onChange={(e) => set({ minCgpa: Number(e.target.value) })} /></label>
          <label>Required experience (months)<input type="number" min={0} value={r.minExperienceMonths ?? ''} onChange={(e) => req({ minExperienceMonths: e.target.value ? Number(e.target.value) : null })} /></label>
        </div>
        <fieldset><legend>Mandatory eligibility conditions</legend>{gate('cgpaMandatory', 'Minimum CGPA')}{gate('degreeMandatory', 'Degree')}{gate('graduationYearMandatory', 'Graduation year')}{gate('experienceMandatory', 'Experience')}</fieldset>
        <fieldset><legend>Scoring weights (total {total}%)</legend>
          <label>Candidate level<select value={r.experienceLevel} onChange={(e) => req({ experienceLevel: e.target.value as Requirements['experienceLevel'], weights: null })}><option value="FRESHER">Fresher</option><option value="EXPERIENCED">Experienced</option></select></label>
          <div className="grid cols-4">{Object.entries(LABELS).map(([k, label]) => <label key={k}>{label}<input type="number" min={0} max={100} value={weights[k] ?? 0} onChange={(e) => req({ weights: { ...weights, [k]: Number(e.target.value) } })} /></label>)}</div>
          {total !== 100 && <p className="error">Weights must add up to 100.</p>}
        </fieldset>
        <label className="check"><input type="checkbox" checked={f.open} onChange={(e) => set({ open: e.target.checked })} />Opening is active</label>
        <div className="row end"><button type="button" onClick={onClose}>Cancel</button><button className="primary" disabled={busy || total !== 100}>Save</button></div>
      </form>
    </Modal>
  );
}

export default function Jobs() {
  const { toast, confirm } = useUi();
  const { data, error, reload } = useLoad<Job[]>('/job-profiles');
  const [edit, setEdit] = useState<Job | 'new' | null>(null);
  const act = async (fn: () => Promise<string>) => { try { toast(await fn()); reload(); } catch (e) { toast((e as Error).message, true); } };
  return (
    <>
      <div className="hero"><div><h1>Job openings</h1><p className="muted">Each role has its own requirements and scoring weights.</p></div><button className="primary" onClick={() => setEdit('new')}>New job opening</button></div>
      {error && <p className="error">{error}</p>}
      {!data ? <Skeleton /> : !data.length ? <Empty title="No job openings" hint="Create one to start screening." /> : (
        <div className="grid cols-2">{data.map((j) => (
          <article className="card stack" key={j.id}>
            <div className="row between"><h3>{j.title}</h3><span className={`badge ${j.open ? 'ELIGIBLE' : ''}`}>{j.open ? 'active' : 'closed'}</span></div>
            <p className="muted">{[j.requirements.department, j.requirements.location, j.requirements.employmentType].filter(Boolean).join(' · ') || 'No details'} · {j.screeningCount} applications</p>
            <Chips items={j.requiredSkills} />
            <div className="row">
              <button onClick={() => setEdit(j)}>Edit</button>
              <button disabled={!j.screeningCount} onClick={() => act(async () => `${(await api<{ updated: number }>(`/job-profiles/${j.id}/rescreen`, 'POST')).updated} candidate(s) re-screened`)}>Re-screen</button>
              <button className="danger" onClick={async () => { if (await confirm(`Delete “${j.title}” and its ${j.screeningCount} screening(s)? This cannot be undone.`)) await act(async () => { await api(`/job-profiles/${j.id}`, 'DELETE'); return 'Job deleted'; }); }}>Delete</button>
            </div>
          </article>
        ))}</div>
      )}
      {edit && <Editor job={edit === 'new' ? null : edit} onClose={() => setEdit(null)} onSaved={() => { setEdit(null); reload(); }} />}
    </>
  );
}

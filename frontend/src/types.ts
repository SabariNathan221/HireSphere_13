export type Decision = 'PENDING' | 'SHORTLISTED' | 'REVIEW' | 'REJECTED';
export interface Requirements {
  department: string | null; degrees: string[] | null; graduationYears: number[] | null;
  minExperienceMonths: number | null; experienceLevel: 'FRESHER' | 'EXPERIENCED';
  preferredCertifications: string[] | null; mandatoryCertifications: string[] | null; mandatorySkills: string[] | null;
  location: string | null; employmentType: string | null; cgpaMandatory: boolean; degreeMandatory: boolean;
  graduationYearMandatory: boolean; experienceMandatory: boolean; weights: Record<string, number> | null;
}
export interface JobInput {
  title: string; description: string; minCgpa: number; requiredSkills: string[]; preferredSkills: string[];
  requirements: Requirements; open: boolean;
}
export interface Job extends JobInput { id: number; screeningCount: number; }
export interface Profile {
  name: string | null; email: string | null; phone: string | null; location: string | null; linkedin: string | null;
  github: string | null; portfolio: string | null; cgpa: number | null; percentage: number | null;
  education: { degree: string | null; department: string | null; institution: string | null; graduationYear: number | null; evidence: string }[];
  skills: string[]; skillGroups: Record<string, string[]>;
  experience: { title: string | null; company: string | null; duration: string | null; months: number; internship: boolean; details: string[]; technologies: string[] }[];
  projects: { title: string; details: string[]; technologies: string[]; links: string[] }[];
  certifications: string[]; achievements: string[]; languages: string[];
  softSkills: { name: string; evidence: string }[]; confidence: Record<string, string>;
}
export interface Evaluation {
  overallScore: number; skillMatchPercent: number | null;
  categories: { key: string; label: string; score: number | null; weight: number; explanation: string }[];
  checks: { requirement: string; result: 'PASS' | 'FAIL' | 'UNKNOWN'; detail: string }[];
  matchedRequired: string[]; missingRequired: string[]; matchedPreferred: string[]; missingPreferred: string[];
  strengths: string[]; improvements: string[];
}
export interface Candidate {
  id: number; jobProfileId: number; jobProfileTitle: string; candidateName: string; email: string | null;
  phone: string | null; fileName: string | null; cgpa: number | null; overallScore: number; status: string;
  extractedSkills: string[]; matchedRequiredSkills: string[]; missingRequiredSkills: string[];
  reasons: string[]; warnings: string[]; createdAt: string; resumeText: string | null; eligibility: string | null;
  decision: Decision; decisionReason: string | null; experienceMonths: number | null;
  profile: Profile | null; evaluation: Evaluation | null;
}
export interface Count { label: string; value: number }
export interface Analytics {
  total: number; shortlisted: number; rejected: number; review: number; pending: number; eligible: number;
  averageScore: number | null; funnel: Count[]; scores: Count[]; jobs: Count[]; timeline: Count[]; skills: Count[];
  missing: Count[]; education: Count[]; experience: Count[]; top: Candidate[]; recent: Candidate[];
}
export interface Event { id: number; type: string; author: string; fromValue: string | null; toValue: string | null; note: string | null; createdAt: string }
export interface User { id: number; username: string; fullName: string; role: string }
export interface Page<T> { content: T[]; page: number; totalPages: number; totalElements: number }

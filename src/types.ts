export type OfficialRole =
  | 'city'
  | 'mayor'
  | 'president'
  | 'governor'
  | 'legislature'
  | 'agency';

export type PolicyCategory =
  | 'transit'
  | 'housing'
  | 'climate'
  | 'economy'
  | 'education'
  | 'infrastructure'
  | 'healthcare'
  | 'safety';

export type PromiseStatus = 'kept' | 'in_progress' | 'broken' | 'pending';

export type BackdropKey = 'city-hall' | 'capitol' | 'transit' | 'neighborhood';

export interface CivicPromise {
  id: string;
  ownerId: string;
  authorName: string;
  officialName: string;
  officialRole: OfficialRole;
  location: string;
  category: PolicyCategory;
  title: string;
  details: string;
  targetDate: string;
  status: PromiseStatus;
  sourceUrl: string;
  sourceTitle: string;
  sourceDomain: string;
  backdropKey: BackdropKey;
  endorseCount: number;
  isPublic: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface SourceVerification {
  id: string;
  promiseId: string;
  ownerId: string;
  authorName: string;
  verdict: PromiseStatus;
  sourceUrl: string;
  sourceTitle: string;
  sourceDomain: string;
  note: string;
  isPublic: boolean;
  createdAt: string;
}

export type RoleFilter = 'all' | OfficialRole | 'saved';
export type StatusFilter = 'all' | PromiseStatus;

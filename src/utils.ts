import type { BackdropKey, OfficialRole, PolicyCategory, PromiseStatus } from './types';

export const ROLE_LABELS: Record<OfficialRole, string> = {
  mayor: 'Mayor',
  city: 'City',
  president: 'President',
  governor: 'Governor',
  legislature: 'Legislature',
  agency: 'Agency',
};

export const CATEGORY_LABELS: Record<PolicyCategory, string> = {
  transit: 'Transit',
  housing: 'Housing',
  climate: 'Climate',
  economy: 'Economy',
  education: 'Education',
  infrastructure: 'Infrastructure',
  healthcare: 'Healthcare',
  safety: 'Safety',
};

export const STATUS_META: Record<
  PromiseStatus,
  { label: string; shortLabel: string; description: string }
> = {
  kept: {
    label: 'Kept',
    shortLabel: 'KEPT',
    description: 'Goal completed and confirmed by source',
  },
  in_progress: {
    label: 'In Progress',
    shortLabel: 'IN PROGRESS',
    description: 'Active work or partial delivery underway',
  },
  broken: {
    label: 'Broken',
    shortLabel: 'BROKEN',
    description: 'Missed target, abandoned, or reversed',
  },
  pending: {
    label: 'Pending',
    shortLabel: 'PENDING',
    description: 'Announced promise awaiting outcome evidence',
  },
};

export const BACKDROP_OPTIONS: { key: BackdropKey; label: string; src: string }[] = [
  { key: 'city-hall', label: 'City Hall', src: '/backdrops/city-hall.jpg' },
  { key: 'capitol', label: 'Capitol', src: '/backdrops/capitol.jpg' },
  { key: 'transit', label: 'Transit', src: '/backdrops/transit.jpg' },
  { key: 'neighborhood', label: 'Neighborhood', src: '/backdrops/neighborhood.jpg' },
];

export function getBackdropSrc(key: BackdropKey): string {
  const found = BACKDROP_OPTIONS.find((item) => item.key === key);
  return found ? found.src : '/backdrops/city-hall.jpg';
}

export function validateSourceUrl(
  raw: string,
): { valid: true; url: string; domain: string } | { valid: false; error: string } {
  const trimmed = raw.trim();
  if (!trimmed) {
    return { valid: false, error: 'A verifiable source URL is required.' };
  }
  if (trimmed.length > 500) {
    return { valid: false, error: 'Source URL must be 500 characters or fewer.' };
  }
  if (/\s/.test(trimmed)) {
    return { valid: false, error: 'Source URL cannot contain spaces.' };
  }
  if (!/^https?:\/\/[^\s]+$/.test(trimmed)) {
    return { valid: false, error: 'Source URL must start with https:// or http://' };
  }
  try {
    const parsed = new URL(trimmed);
    const hostname = parsed.hostname.replace(/^www\./i, '').toLowerCase();
    if (!hostname || !hostname.includes('.') || hostname.length > 100) {
      return { valid: false, error: 'Enter a complete public web address (e.g., https://boston.gov/...).' };
    }
    return { valid: true, url: parsed.toString(), domain: hostname };
  } catch {
    return { valid: false, error: 'Enter a valid source URL starting with https://.' };
  }
}

export function shuffleArray<T>(items: T[]): T[] {
  const copy = [...items];
  for (let i = copy.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function formatShortDate(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return date.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export function getPublicAuthorName(displayName: string | null | undefined): string {
  const clean = (displayName || '').trim();
  if (!clean) {
    return 'Civic Contributor';
  }
  return clean.slice(0, 80);
}

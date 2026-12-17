import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  query,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import {
  BadgeCheck,
  Bookmark,
  ChevronDown,
  ChevronUp,
  ExternalLink,
  LogIn,
  LogOut,
  Plus,
  Shuffle,
  SlidersHorizontal,
} from 'lucide-react';
import {
  auth,
  db,
  getStandaloneBrowserUrl,
  handleFirestoreError,
  OperationType,
  signInWithGoogle,
  signOutUser,
} from './firebase';
import type {
  BackdropKey,
  CivicPromise,
  OfficialRole,
  PolicyCategory,
  PromiseStatus,
  RoleFilter,
  SourceVerification,
  StatusFilter,
} from './types';
import { getPublicAuthorName, ROLE_LABELS, shuffleArray, STATUS_META } from './utils';
import { PromiseReelCard } from './components/PromiseReelCard';
import { SourcesDrawer } from './components/SourcesDrawer';
import { PostPromiseModal } from './components/PostPromiseModal';

const ROLE_TABS: { key: RoleFilter; label: string }[] = [
  { key: 'all', label: 'For You' },
  { key: 'mayor', label: 'Mayors' },
  { key: 'city', label: 'Cities' },
  { key: 'president', label: 'Presidents' },
  { key: 'governor', label: 'Governors' },
  { key: 'legislature', label: 'Legislature' },
  { key: 'saved', label: 'Saved' },
];

const STATUS_TABS: { key: StatusFilter; label: string }[] = [
  { key: 'all', label: 'All' },
  { key: 'kept', label: 'Kept' },
  { key: 'in_progress', label: 'In Progress' },
  { key: 'broken', label: 'Broken' },
  { key: 'pending', label: 'Pending' },
];

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [promises, setPromises] = useState<CivicPromise[]>([]);
  const [verifications, setVerifications] = useState<SourceVerification[]>([]);
  const [endorsedIds, setEndorsedIds] = useState<Set<string>>(new Set());
  const [loading, setLoading] = useState(true);
  const [feedOrderIds, setFeedOrderIds] = useState<string[]>([]);

  const [roleFilter, setRoleFilter] = useState<RoleFilter>('all');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('all');
  const [showMobileStatusBar, setShowMobileStatusBar] = useState(false);

  const [activeIndex, setActiveIndex] = useState(0);
  const [drawerPromiseId, setDrawerPromiseId] = useState<string | null>(null);
  const [drawerVerifyMode, setDrawerVerifyMode] = useState(false);
  const [postModalOpen, setPostModalOpen] = useState(false);
  const [endorsingId, setEndorsingId] = useState<string | null>(null);

  const [toast, setToast] = useState<string | null>(null);
  const [authBanner, setAuthBanner] = useState<{ message: string; url: string | null } | null>(
    null,
  );

  const reelRef = useRef<HTMLDivElement | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  const showToast = useCallback((message: string) => {
    setToast(message);
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
    }, 3200);
  }, []);

  // Auth listener + private per-user endorsements subscription
  useEffect(() => {
    let unsubEndorsements: Unsubscribe | null = null;

    const unsubAuth = onAuthStateChanged(auth, (nextUser) => {
      setUser(nextUser);
      if (nextUser) {
        setAuthBanner(null);
      }
      unsubEndorsements?.();
      unsubEndorsements = null;

      if (!nextUser) {
        setEndorsedIds(new Set());
        return;
      }

      const endorsementsQuery = query(
        collection(db, 'endorsements'),
        where('ownerId', '==', nextUser.uid),
      );
      unsubEndorsements = onSnapshot(
        endorsementsQuery,
        (snap) => {
          const next = new Set<string>();
          snap.forEach((docSnap) => {
            const data = docSnap.data();
            if (typeof data.promiseId === 'string') {
              next.add(data.promiseId);
            }
          });
          setEndorsedIds(next);
        },
        (err) => {
          try {
            handleFirestoreError(err, OperationType.LIST, 'endorsements');
          } catch {
            // Logged in structured JSON format
          }
        },
      );
    });

    return () => {
      unsubEndorsements?.();
      unsubAuth();
    };
  }, []);

  // Public promises subscription (always filtered by isPublic == true)
  useEffect(() => {
    const promisesQuery = query(collection(db, 'promises'), where('isPublic', '==', true));
    const unsub = onSnapshot(
      promisesQuery,
      (snap) => {
        const list: CivicPromise[] = [];
        snap.forEach((docSnap) => {
          const d = docSnap.data();
          list.push({
            id: docSnap.id,
            ownerId: String(d.ownerId || ''),
            authorName: String(d.authorName || 'Civic Contributor'),
            officialName: String(d.officialName || ''),
            officialRole: (d.officialRole || 'city') as OfficialRole,
            location: String(d.location || ''),
            category: (d.category || 'infrastructure') as PolicyCategory,
            title: String(d.title || ''),
            details: String(d.details || ''),
            targetDate: String(d.targetDate || ''),
            status: (d.status || 'pending') as PromiseStatus,
            sourceUrl: String(d.sourceUrl || ''),
            sourceTitle: String(d.sourceTitle || ''),
            sourceDomain: String(d.sourceDomain || ''),
            backdropKey: (d.backdropKey || 'city-hall') as BackdropKey,
            endorseCount: Number(d.endorseCount || 0),
            isPublic: Boolean(d.isPublic),
            createdAt: String(d.createdAt || ''),
            updatedAt: String(d.updatedAt || ''),
          });
        });

        setPromises(list);
        setLoading(false);

        setFeedOrderIds((prevOrder) => {
          const incomingIds = new Set(list.map((p) => p.id));
          if (prevOrder.length === 0) {
            const shuffled = shuffleArray(list.map((p) => p.id));
            const sharedParam = new URLSearchParams(window.location.search).get('promise');
            if (sharedParam && incomingIds.has(sharedParam)) {
              return [sharedParam, ...shuffled.filter((id) => id !== sharedParam)];
            }
            return shuffled;
          }
          const keptExisting = prevOrder.filter((id) => incomingIds.has(id));
          const existingSet = new Set(keptExisting);
          const brandNew = list.filter((p) => !existingSet.has(p.id)).map((p) => p.id);
          return [...brandNew, ...keptExisting];
        });
      },
      (err) => {
        setLoading(false);
        try {
          handleFirestoreError(err, OperationType.LIST, 'promises');
        } catch {
          showToast('Unable to load promises right now.');
        }
      },
    );

    return () => unsub();
  }, [showToast]);

  // Public verifications subscription (always filtered by isPublic == true)
  useEffect(() => {
    const verificationsQuery = query(
      collection(db, 'verifications'),
      where('isPublic', '==', true),
    );
    const unsub = onSnapshot(
      verificationsQuery,
      (snap) => {
        const list: SourceVerification[] = [];
        snap.forEach((docSnap) => {
          const d = docSnap.data();
          list.push({
            id: docSnap.id,
            promiseId: String(d.promiseId || ''),
            ownerId: String(d.ownerId || ''),
            authorName: String(d.authorName || 'Civic Contributor'),
            verdict: (d.verdict || 'pending') as PromiseStatus,
            sourceUrl: String(d.sourceUrl || ''),
            sourceTitle: String(d.sourceTitle || ''),
            sourceDomain: String(d.sourceDomain || ''),
            note: String(d.note || ''),
            isPublic: Boolean(d.isPublic),
            createdAt: String(d.createdAt || ''),
          });
        });
        list.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
        setVerifications(list);
      },
      (err) => {
        try {
          handleFirestoreError(err, OperationType.LIST, 'verifications');
        } catch {
          // Structured error logged
        }
      },
    );

    return () => unsub();
  }, []);

  const verificationsByPromise = useMemo(() => {
    const map = new Map<string, SourceVerification[]>();
    for (const ver of verifications) {
      const arr = map.get(ver.promiseId) || [];
      arr.push(ver);
      map.set(ver.promiseId, arr);
    }
    return map;
  }, [verifications]);

  const orderedFeed = useMemo(() => {
    const byId = new Map(promises.map((p) => [p.id, p]));
    const ordered: CivicPromise[] = [];
    for (const id of feedOrderIds) {
      const found = byId.get(id);
      if (found) ordered.push(found);
    }
    for (const item of promises) {
      if (!feedOrderIds.includes(item.id)) {
        ordered.push(item);
      }
    }

    return ordered.filter((item) => {
      if (roleFilter === 'saved') {
        const isMineOrSaved =
          endorsedIds.has(item.id) || (user !== null && item.ownerId === user.uid);
        if (!isMineOrSaved) return false;
      } else if (roleFilter !== 'all' && item.officialRole !== roleFilter) {
        return false;
      }

      if (statusFilter !== 'all') {
        const latestVer = verificationsByPromise.get(item.id)?.[0];
        const effectiveStatus = latestVer ? latestVer.verdict : item.status;
        if (effectiveStatus !== statusFilter) return false;
      }
      return true;
    });
  }, [promises, feedOrderIds, roleFilter, statusFilter, endorsedIds, user, verificationsByPromise]);

  // Track active slide via IntersectionObserver
  useEffect(() => {
    const container = reelRef.current;
    if (!container) return;

    const slides = Array.from(container.querySelectorAll<HTMLElement>('.reel-slide'));
    if (slides.length === 0) {
      setActiveIndex(0);
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting && entry.intersectionRatio >= 0.55) {
            const idx = slides.indexOf(entry.target as HTMLElement);
            if (idx >= 0) {
              setActiveIndex(idx);
            }
          }
        }
      },
      { root: container, threshold: 0.6 },
    );

    slides.forEach((slide) => observer.observe(slide));
    return () => observer.disconnect();
  }, [orderedFeed]);

  const scrollToSlide = useCallback((nextIndex: number) => {
    const container = reelRef.current;
    if (!container) return;
    const slides = container.querySelectorAll<HTMLElement>('.reel-slide');
    const clamped = Math.max(0, Math.min(nextIndex, slides.length - 1));
    slides[clamped]?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, []);

  const handleShuffle = useCallback(() => {
    setFeedOrderIds((prev) => shuffleArray(prev.length > 0 ? prev : promises.map((p) => p.id)));
    if (reelRef.current) {
      reelRef.current.scrollTo({ top: 0, behavior: 'smooth' });
    }
    setActiveIndex(0);
    showToast('Feed shuffled randomly');
  }, [promises, showToast]);

  // Keyboard navigation on desktop
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (drawerPromiseId || postModalOpen) {
        if (event.key === 'Escape') {
          setDrawerPromiseId(null);
          setPostModalOpen(false);
        }
        return;
      }
      const tag = (event.target as HTMLElement | null)?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;

      if (event.key === 'ArrowDown' || event.key === 'j') {
        event.preventDefault();
        scrollToSlide(activeIndex + 1);
      } else if (event.key === 'ArrowUp' || event.key === 'k') {
        event.preventDefault();
        scrollToSlide(activeIndex - 1);
      } else if (event.key.toLowerCase() === 's') {
        event.preventDefault();
        handleShuffle();
      } else if (event.key.toLowerCase() === 'v') {
        const current = orderedFeed[activeIndex];
        if (current) {
          event.preventDefault();
          setDrawerPromiseId(current.id);
          setDrawerVerifyMode(true);
        }
      }
    }

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeIndex, drawerPromiseId, postModalOpen, orderedFeed, scrollToSlide, handleShuffle]);

  async function ensureSignedIn(): Promise<User | null> {
    if (auth.currentUser) {
      return auth.currentUser;
    }
    const result = await signInWithGoogle();
    if (result.user) {
      setAuthBanner(null);
      return result.user;
    }
    if (result.errorMessage || result.fallbackUrl) {
      setAuthBanner({
        message:
          result.errorMessage ||
          'Open Kept in a full browser tab to complete Google Sign-In.',
        url: result.fallbackUrl || getStandaloneBrowserUrl(),
      });
    }
    return null;
  }

  async function handleManualSignIn() {
    const signedIn = await ensureSignedIn();
    if (signedIn) {
      showToast(`Signed in as ${getPublicAuthorName(signedIn.displayName)}`);
    }
  }

  async function handleSignOut() {
    await signOutUser();
    if (roleFilter === 'saved') {
      setRoleFilter('all');
    }
    showToast('Signed out');
  }

  async function handleEndorse(promiseId: string) {
    const activeUser = await ensureSignedIn();
    if (!activeUser) return;

    setEndorsingId(promiseId);
    try {
      const idToken = await activeUser.getIdToken();
      const response = await fetch(`/api/promises/${encodeURIComponent(promiseId)}/endorse`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${idToken}`,
        },
      });
      if (!response.ok) {
        const body = await response.json().catch(() => ({}));
        throw new Error(body.error || 'Could not update endorsement.');
      }
      const data = await response.json();
      showToast(data.endorsed ? 'Saved & endorsed' : 'Removed from saved');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to save endorsement.');
    } finally {
      setEndorsingId(null);
    }
  }

  async function handleCreatePromise(payload: {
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
  }): Promise<boolean> {
    const activeUser = await ensureSignedIn();
    if (!activeUser) return false;

    const now = new Date().toISOString();
    try {
      const ref = await addDoc(collection(db, 'promises'), {
        ownerId: activeUser.uid,
        authorName: getPublicAuthorName(activeUser.displayName),
        officialName: payload.officialName,
        officialRole: payload.officialRole,
        location: payload.location,
        category: payload.category,
        title: payload.title,
        details: payload.details,
        targetDate: payload.targetDate,
        status: payload.status,
        sourceUrl: payload.sourceUrl,
        sourceTitle: payload.sourceTitle,
        sourceDomain: payload.sourceDomain,
        backdropKey: payload.backdropKey,
        endorseCount: 0,
        isPublic: true,
        createdAt: now,
        updatedAt: now,
      });

      setRoleFilter('all');
      setStatusFilter('all');
      setFeedOrderIds((prev) => [ref.id, ...prev.filter((id) => id !== ref.id)]);
      if (reelRef.current) {
        reelRef.current.scrollTo({ top: 0, behavior: 'smooth' });
      }
      setActiveIndex(0);
      showToast('Promise published to Kept');
      return true;
    } catch (err) {
      try {
        handleFirestoreError(err, OperationType.CREATE, 'promises');
      } catch {
        showToast('Could not publish promise. Check required fields and try again.');
      }
      return false;
    }
  }

  async function handleSubmitVerification(payload: {
    promiseId: string;
    verdict: PromiseStatus;
    sourceUrl: string;
    sourceTitle: string;
    sourceDomain: string;
    note: string;
  }): Promise<boolean> {
    const activeUser = await ensureSignedIn();
    if (!activeUser) return false;

    try {
      await addDoc(collection(db, 'verifications'), {
        promiseId: payload.promiseId,
        ownerId: activeUser.uid,
        authorName: getPublicAuthorName(activeUser.displayName),
        verdict: payload.verdict,
        sourceUrl: payload.sourceUrl,
        sourceTitle: payload.sourceTitle,
        sourceDomain: payload.sourceDomain,
        note: payload.note,
        isPublic: true,
        createdAt: new Date().toISOString(),
      });
      showToast(`Confirmed as ${STATUS_META[payload.verdict].label} with source`);
      return true;
    } catch (err) {
      try {
        handleFirestoreError(err, OperationType.CREATE, 'verifications');
      } catch {
        showToast('Could not save source confirmation.');
      }
      return false;
    }
  }

  async function handleDeletePromise(promiseId: string): Promise<void> {
    if (!auth.currentUser) return;
    try {
      await deleteDoc(doc(db, 'promises', promiseId));
      showToast('Promise removed');
    } catch (err) {
      try {
        handleFirestoreError(err, OperationType.DELETE, `promises/${promiseId}`);
      } catch {
        showToast('Could not delete promise.');
      }
    }
  }

  async function handleDeleteVerification(verificationId: string): Promise<void> {
    if (!auth.currentUser) return;
    try {
      await deleteDoc(doc(db, 'verifications', verificationId));
      showToast('Verification removed');
    } catch (err) {
      try {
        handleFirestoreError(err, OperationType.DELETE, `verifications/${verificationId}`);
      } catch {
        showToast('Could not delete verification.');
      }
    }
  }

  function handleShare(promise: CivicPromise) {
    const url = new URL(window.location.href);
    url.searchParams.set('promise', promise.id);
    const shareText = `${promise.officialName} promised: "${promise.title}" — check sources on Kept`;

    if (navigator.share) {
      navigator
        .share({ title: 'Kept', text: shareText, url: url.toString() })
        .catch(() => {
          navigator.clipboard?.writeText(url.toString());
          showToast('Promise link copied');
        });
      return;
    }

    navigator.clipboard?.writeText(url.toString());
    showToast('Promise link copied');
  }

  const activePromise = orderedFeed[activeIndex] ?? null;
  const drawerPromise = drawerPromiseId
    ? promises.find((p) => p.id === drawerPromiseId) ?? null
    : null;

  return (
    <div className="app-shell">
      {/* Desktop Left Sidebar */}
      <aside className="desktop-rail-left" aria-label="Kept navigation and filters">
        <div className="brand-block">
          <div className="brand-mark-row">
            <img
              src="/icons/icon-192.png"
              alt="Kept Civic Seal logo"
              className="brand-logo-img"
            />
            <h1 className="brand-wordmark">Kept</h1>
            <span className="brand-edition">CIVIC FEED</span>
          </div>
          <p className="brand-tagline">
            Public promises by cities, mayors, presidents, and governors—verified only with primary
            sources.
          </p>
        </div>

        <nav className="desktop-filter-section" aria-label="Filter by office">
          <p className="rail-section-label">Browse by office</p>
          <div className="desktop-nav-list">
            {ROLE_TABS.map((tab) => (
              <button
                key={tab.key}
                type="button"
                id={`desktop-role-${tab.key}`}
                className={`desktop-nav-btn ${roleFilter === tab.key ? 'is-active' : ''}`}
                onClick={() => {
                  if (tab.key === 'saved' && !user) {
                    handleManualSignIn();
                    return;
                  }
                  setRoleFilter(tab.key);
                  setActiveIndex(0);
                  reelRef.current?.scrollTo({ top: 0 });
                }}
              >
                <span>{tab.label}</span>
                {tab.key === 'saved' && endorsedIds.size > 0 && (
                  <span className="nav-count">{endorsedIds.size}</span>
                )}
              </button>
            ))}
          </div>
        </nav>

        <div className="desktop-filter-section">
          <p className="rail-section-label">Status verdict</p>
          <div className="status-filter-pills">
            {STATUS_TABS.map((tab) => (
              <button
                key={tab.key}
                type="button"
                className={`filter-pill ${statusFilter === tab.key ? 'is-active' : ''}`}
                onClick={() => {
                  setStatusFilter(tab.key);
                  setActiveIndex(0);
                  reelRef.current?.scrollTo({ top: 0 });
                }}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        <div className="desktop-cta-stack">
          <button
            type="button"
            id="desktop-post-btn"
            className="primary-btn full-width"
            onClick={() => setPostModalOpen(true)}
          >
            <Plus size={17} aria-hidden="true" />
            <span>Log a Promise</span>
          </button>

          <button
            type="button"
            id="desktop-shuffle-btn"
            className="secondary-btn full-width"
            onClick={handleShuffle}
          >
            <Shuffle size={15} aria-hidden="true" />
            <span>Shuffle Random Feed</span>
          </button>
        </div>

        <div className="account-footer">
          {user ? (
            <div className="account-card">
              <div className="account-meta">
                <span className="account-name">{getPublicAuthorName(user.displayName)}</span>
                <span className="account-sub">Signed in with Google</span>
              </div>
              <button
                type="button"
                id="desktop-signout-btn"
                className="icon-ghost-btn"
                onClick={handleSignOut}
                title="Sign out"
                aria-label="Sign out"
              >
                <LogOut size={16} aria-hidden="true" />
              </button>
            </div>
          ) : (
            <button
              type="button"
              id="desktop-signin-btn"
              className="secondary-btn full-width"
              onClick={handleManualSignIn}
            >
              <LogIn size={15} aria-hidden="true" />
              <span>Sign in with Google</span>
            </button>
          )}
        </div>
      </aside>

      {/* Center TikTok-Style Vertical Stage */}
      <main className="reel-stage" aria-label="Civic promises feed">
        {/* Floating Mobile / Compact Top Bar */}
        <header className="mobile-top-bar">
          <div className="mobile-top-row">
            <span className="mobile-brand-lockup">
              <img
                src="/icons/icon-192.png"
                alt="Kept Civic Seal logo"
                className="mobile-logo-img"
              />
              <span className="mobile-wordmark">Kept</span>
            </span>
            <div className="mobile-top-actions">
              <button
                type="button"
                className={`mobile-icon-btn ${statusFilter !== 'all' ? 'has-dot' : ''}`}
                onClick={() => setShowMobileStatusBar((prev) => !prev)}
                aria-label="Filter by status"
                aria-expanded={showMobileStatusBar}
              >
                <SlidersHorizontal size={16} aria-hidden="true" />
              </button>
              <button
                type="button"
                className="mobile-icon-btn"
                onClick={handleShuffle}
                aria-label="Shuffle feed"
              >
                <Shuffle size={16} aria-hidden="true" />
              </button>
              {user ? (
                <button
                  type="button"
                  className="mobile-account-pill"
                  onClick={handleSignOut}
                  title="Sign out"
                >
                  <span>{getPublicAuthorName(user.displayName).split(' ')[0]}</span>
                  <LogOut size={13} aria-hidden="true" />
                </button>
              ) : (
                <button
                  type="button"
                  id="mobile-signin-btn"
                  className="mobile-account-pill"
                  onClick={handleManualSignIn}
                >
                  <LogIn size={13} aria-hidden="true" />
                  <span>Sign in</span>
                </button>
              )}
            </div>
          </div>

          <div className="mobile-role-strip" role="tablist" aria-label="Filter promises by office">
            {ROLE_TABS.map((tab) => (
              <button
                key={tab.key}
                type="button"
                role="tab"
                aria-selected={roleFilter === tab.key}
                className={`mobile-role-tab ${roleFilter === tab.key ? 'is-active' : ''}`}
                onClick={() => {
                  if (tab.key === 'saved' && !user) {
                    handleManualSignIn();
                    return;
                  }
                  setRoleFilter(tab.key);
                  setActiveIndex(0);
                  reelRef.current?.scrollTo({ top: 0 });
                }}
              >
                {tab.label}
              </button>
            ))}
          </div>

          {showMobileStatusBar && (
            <div className="mobile-status-strip">
              {STATUS_TABS.map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  className={`filter-pill ${statusFilter === tab.key ? 'is-active' : ''}`}
                  onClick={() => {
                    setStatusFilter(tab.key);
                    setActiveIndex(0);
                    reelRef.current?.scrollTo({ top: 0 });
                  }}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          )}
        </header>

        {authBanner && (
          <div className="auth-fallback-banner" role="alert">
            <span>{authBanner.message}</span>
            {authBanner.url && (
              <a
                href={authBanner.url}
                target="_blank"
                rel="noopener noreferrer"
                className="auth-fallback-link"
              >
                <span>Open in Browser to Sign In</span>
                <ExternalLink size={13} aria-hidden="true" />
              </a>
            )}
          </div>
        )}

        <div className="reel-viewport" ref={reelRef}>
          {loading ? (
            <div className="reel-empty-state">
              <div className="loading-spinner" aria-hidden="true" />
              <p className="empty-title">Loading civic promises…</p>
            </div>
          ) : orderedFeed.length === 0 ? (
            <div className="reel-empty-state">
              <p className="empty-eyebrow">No matching promises</p>
              <h2 className="empty-title">
                {roleFilter === 'saved'
                  ? 'You haven’t saved any promises yet.'
                  : 'No promises match this filter yet.'}
              </h2>
              <p className="empty-desc">
                {roleFilter === 'saved'
                  ? 'Tap the bookmark icon on any promise in the feed to keep track of it here.'
                  : 'Clear your filters or be the first to log a sourced promise for this category.'}
              </p>
              <div className="empty-actions">
                <button
                  type="button"
                  className="secondary-btn"
                  onClick={() => {
                    setRoleFilter('all');
                    setStatusFilter('all');
                  }}
                >
                  Reset filters
                </button>
                <button
                  type="button"
                  className="primary-btn"
                  onClick={() => setPostModalOpen(true)}
                >
                  <Plus size={16} aria-hidden="true" />
                  <span>Log a Promise</span>
                </button>
              </div>
            </div>
          ) : (
            orderedFeed.map((item, idx) => (
              <PromiseReelCard
                key={item.id}
                promise={item}
                verifications={verificationsByPromise.get(item.id) || []}
                index={idx}
                total={orderedFeed.length}
                isEndorsed={endorsedIds.has(item.id)}
                isOwner={Boolean(user && user.uid === item.ownerId)}
                isEndorsing={endorsingId === item.id}
                onEndorse={handleEndorse}
                onOpenSources={(target, startInVerify) => {
                  setDrawerPromiseId(target.id);
                  setDrawerVerifyMode(startInVerify);
                }}
                onShare={handleShare}
                onShuffle={handleShuffle}
                onDeletePromise={handleDeletePromise}
              />
            ))
          )}
        </div>

        {/* Mobile Bottom Dock */}
        <nav className="mobile-bottom-dock" aria-label="Primary actions">
          <button
            type="button"
            className={`dock-btn ${roleFilter !== 'saved' ? 'is-active' : ''}`}
            onClick={() => {
              setRoleFilter('all');
              setActiveIndex(0);
              reelRef.current?.scrollTo({ top: 0, behavior: 'smooth' });
            }}
          >
            <Shuffle size={18} aria-hidden="true" />
            <span>Feed</span>
          </button>

          <button
            type="button"
            id="mobile-verify-dock-btn"
            className="dock-btn"
            disabled={!activePromise}
            onClick={() => {
              if (activePromise) {
                setDrawerPromiseId(activePromise.id);
                setDrawerVerifyMode(true);
              }
            }}
          >
            <BadgeCheck size={18} aria-hidden="true" />
            <span>Verify</span>
          </button>

          <button
            type="button"
            id="mobile-post-btn"
            className="dock-post-btn"
            onClick={() => setPostModalOpen(true)}
            aria-label="Log a new promise"
          >
            <Plus size={22} aria-hidden="true" />
          </button>

          <button
            type="button"
            className={`dock-btn ${roleFilter === 'saved' ? 'is-active' : ''}`}
            onClick={() => {
              if (!user) {
                handleManualSignIn();
                return;
              }
              setRoleFilter('saved');
              setActiveIndex(0);
              reelRef.current?.scrollTo({ top: 0 });
            }}
          >
            <Bookmark size={18} aria-hidden="true" />
            <span>Saved</span>
          </button>
        </nav>
      </main>

      {/* Desktop Right Scroll Controls & Context */}
      <aside className="desktop-rail-right" aria-label="Reel navigation controls">
        <div className="scroll-stepper">
          <button
            type="button"
            className="stepper-btn"
            disabled={activeIndex <= 0}
            onClick={() => scrollToSlide(activeIndex - 1)}
            aria-label="Previous promise"
            title="Previous promise (Up arrow)"
          >
            <ChevronUp size={22} aria-hidden="true" />
          </button>
          <span className="stepper-count">
            {orderedFeed.length > 0 ? `${activeIndex + 1} / ${orderedFeed.length}` : '0 / 0'}
          </span>
          <button
            type="button"
            className="stepper-btn"
            disabled={activeIndex >= orderedFeed.length - 1}
            onClick={() => scrollToSlide(activeIndex + 1)}
            aria-label="Next promise"
            title="Next promise (Down arrow)"
          >
            <ChevronDown size={22} aria-hidden="true" />
          </button>
        </div>

        {activePromise && (
          <div className="rail-context-card">
            <p className="rail-section-label">Active record</p>
            <p className="rail-context-official">
              {ROLE_LABELS[activePromise.officialRole]} · {activePromise.location}
            </p>
            <p className="rail-context-hint">
              Press <kbd>↑</kbd> <kbd>↓</kbd> to scroll, <kbd>S</kbd> to shuffle, or <kbd>V</kbd> to
              verify with a source.
            </p>
          </div>
        )}
      </aside>

      {/* Slide-Up Drawers / Modals */}
      <SourcesDrawer
        promise={drawerPromise}
        verifications={drawerPromise ? verificationsByPromise.get(drawerPromise.id) || [] : []}
        initialShowForm={drawerVerifyMode}
        currentUserId={user?.uid ?? null}
        onClose={() => setDrawerPromiseId(null)}
        onSubmitVerification={handleSubmitVerification}
        onDeleteVerification={handleDeleteVerification}
      />

      <PostPromiseModal
        open={postModalOpen}
        isSignedIn={Boolean(user)}
        onClose={() => setPostModalOpen(false)}
        onCreatePromise={handleCreatePromise}
      />

      {toast && (
        <div className="toast-pill" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </div>
  );
}

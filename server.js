import express from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { initializeApp, getApps, applicationDefault } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const configPath = path.join(__dirname, 'firebase-applet-config.json');
const firebaseConfig = JSON.parse(fs.readFileSync(configPath, 'utf8'));

const adminApp =
  getApps().length > 0
    ? getApps()[0]
    : initializeApp({
        credential: applicationDefault(),
        projectId: firebaseConfig.projectId,
      });

const adminAuth = getAuth(adminApp);
const db = getFirestore(adminApp, firebaseConfig.firestoreDatabaseId);

const SEED_PROMISES = [
  {
    id: 'seed-boston-fare-free-bus',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'Mayor Michelle Wu',
    officialRole: 'mayor',
    location: 'Boston, MA',
    category: 'transit',
    title: 'Extend fare-free bus service on Routes 23, 28, and 29 through multi-year city funding',
    details:
      'Committed to keeping three of Boston’s highest-ridership bus corridors completely fare-free to cut commute times and lower transit costs for working families across Roxbury, Dorchester, and Mattapan.',
    targetDate: '2026-02-28',
    status: 'kept',
    sourceUrl: 'https://www.boston.gov/departments/transportation/fare-free-bus-program',
    sourceTitle: 'City of Boston — Fare-Free Bus Program Official Status',
    sourceDomain: 'boston.gov',
    backdropKey: 'transit',
    endorseCount: 42,
    isPublic: true,
    createdAt: '2026-01-14T15:00:00.000Z',
    updatedAt: '2026-03-02T18:20:00.000Z',
  },
  {
    id: 'seed-austin-affordable-homes',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'City of Austin',
    officialRole: 'city',
    location: 'Austin, TX',
    category: 'housing',
    title: 'Deliver 60,000 income-restricted affordable housing units under the Strategic Housing Blueprint',
    details:
      'Austin pledged to build or preserve 60,000 affordable homes for households earning 80% or below median family income over a 10-year window funded by housing bonds and land-use incentives.',
    targetDate: '2027-12-31',
    status: 'in_progress',
    sourceUrl: 'https://www.austintexas.gov/department/austin-strategic-housing-blueprint',
    sourceTitle: 'Austin Housing Department — Strategic Housing Blueprint Scorecard',
    sourceDomain: 'austintexas.gov',
    backdropKey: 'neighborhood',
    endorseCount: 31,
    isPublic: true,
    createdAt: '2026-01-22T12:30:00.000Z',
    updatedAt: '2026-04-10T10:00:00.000Z',
  },
  {
    id: 'seed-us-lead-pipes',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'White House & EPA',
    officialRole: 'president',
    location: 'United States',
    category: 'infrastructure',
    title: 'Mandate replacement of every lead drinking water pipe nationwide within 10 years',
    details:
      'Federal commitment paired with Bipartisan Infrastructure Law funding to identify and replace all lead service lines across U.S. municipal water systems and tighten lead action levels.',
    targetDate: '2034-10-01',
    status: 'in_progress',
    sourceUrl: 'https://www.epa.gov/ground-water-and-drinking-water/lead-and-copper-rule-improvements',
    sourceTitle: 'U.S. EPA — Lead and Copper Rule Improvements Final Rule',
    sourceDomain: 'epa.gov',
    backdropKey: 'capitol',
    endorseCount: 58,
    isPublic: true,
    createdAt: '2026-02-03T17:15:00.000Z',
    updatedAt: '2026-05-01T14:40:00.000Z',
  },
  {
    id: 'seed-paris-seine-swimming',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'Mayor Anne Hidalgo',
    officialRole: 'mayor',
    location: 'Paris, France',
    category: 'climate',
    title: 'Open permanent public swimming sites in the Seine River after century-long ban',
    details:
      'Following a €1.4B stormwater basin and wastewater upgrade program, Paris promised to reopen designated swimmable river sites for the general public in summer 2025.',
    targetDate: '2025-07-05',
    status: 'kept',
    sourceUrl: 'https://www.paris.fr/en/pages/swimming-in-the-seine-is-open-to-the-public-31628',
    sourceTitle: 'City of Paris — Public Swimming in the Seine Official Launch',
    sourceDomain: 'paris.fr',
    backdropKey: 'city-hall',
    endorseCount: 64,
    isPublic: true,
    createdAt: '2026-02-11T09:00:00.000Z',
    updatedAt: '2026-06-12T08:15:00.000Z',
  },
  {
    id: 'seed-nyc-congestion-pricing',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'Governor Kathy Hochul',
    officialRole: 'governor',
    location: 'New York, NY',
    category: 'transit',
    title: 'Launch Manhattan Congestion Relief Zone tolling to fund subway and bus modernization',
    details:
      'Committed to activating central business district tolling south of 60th Street to cut gridlock and generate dedicated capital funding for MTA transit accessibility and signaling upgrades.',
    targetDate: '2025-01-05',
    status: 'kept',
    sourceUrl: 'https://congestionreliefzone.mta.info/',
    sourceTitle: 'MTA — Congestion Relief Zone Program Overview & Launch',
    sourceDomain: 'congestionreliefzone.mta.info',
    backdropKey: 'transit',
    endorseCount: 49,
    isPublic: true,
    createdAt: '2026-02-18T14:20:00.000Z',
    updatedAt: '2026-05-20T16:45:00.000Z',
  },
  {
    id: 'seed-chicago-mental-health-clinics',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'Mayor Brandon Johnson',
    officialRole: 'mayor',
    location: 'Chicago, IL',
    category: 'healthcare',
    title: 'Reopen closed public mental health clinics and expand non-police crisis response citywide',
    details:
      'Campaign pledge to reopen public mental health centers shuttered in 2012 and scale the CARE alternate crisis response teams across every police district.',
    targetDate: '2026-12-31',
    status: 'in_progress',
    sourceUrl: 'https://www.chicago.gov/city/en/depts/cdph/provdrs/behavioral_health.html',
    sourceTitle: 'Chicago Dept. of Public Health — Behavioral Health Expansion',
    sourceDomain: 'chicago.gov',
    backdropKey: 'city-hall',
    endorseCount: 27,
    isPublic: true,
    createdAt: '2026-03-04T11:00:00.000Z',
    updatedAt: '2026-06-19T12:10:00.000Z',
  },
  {
    id: 'seed-ca-insulin-cap',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'State of California',
    officialRole: 'legislature',
    location: 'California',
    category: 'healthcare',
    title: 'Produce state-branded CalRx biosimilar insulin at $30 per vial for residents',
    details:
      'California budgeted $100M to manufacture and distribute affordable state-labeled insulin through its CalRx initiative, initially targeting availability by 2024 before revising schedules.',
    targetDate: '2026-06-30',
    status: 'in_progress',
    sourceUrl: 'https://calrx.ca.gov/insulin/',
    sourceTitle: 'CalRx Official — Biosimilar Insulin Program Milestones',
    sourceDomain: 'calrx.ca.gov',
    backdropKey: 'capitol',
    endorseCount: 37,
    isPublic: true,
    createdAt: '2026-03-15T19:00:00.000Z',
    updatedAt: '2026-07-02T15:30:00.000Z',
  },
  {
    id: 'seed-seattle-vision-zero',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    officialName: 'City of Seattle',
    officialRole: 'city',
    location: 'Seattle, WA',
    category: 'safety',
    title: 'Eliminate traffic deaths and serious injuries on city streets by 2030 (Vision Zero)',
    details:
      'Adopted in 2015 with a target of zero traffic fatalities by 2030 through protected intersections, automated speed cameras, and redesigned high-injury arterials.',
    targetDate: '2030-01-01',
    status: 'broken',
    sourceUrl: 'https://www.seattle.gov/transportation/projects-and-programs/safety-first/vision-zero',
    sourceTitle: 'Seattle DOT — Vision Zero Top-to-Bottom Review & Annual Data',
    sourceDomain: 'seattle.gov',
    backdropKey: 'neighborhood',
    endorseCount: 45,
    isPublic: true,
    createdAt: '2026-03-27T16:10:00.000Z',
    updatedAt: '2026-08-01T09:50:00.000Z',
  },
];

const SEED_VERIFICATIONS = [
  {
    id: 'seed-ver-boston-1',
    promiseId: 'seed-boston-fare-free-bus',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    verdict: 'kept',
    sourceUrl: 'https://www.boston.gov/departments/transportation/fare-free-bus-program',
    sourceTitle: 'Boston Transportation Dept. — Program Extension Confirmed',
    sourceDomain: 'boston.gov',
    note: 'Routes 23, 28, and 29 remained fare-free with city-funded MBTA reimbursements, logging faster boarding times and sustained ridership gains.',
    isPublic: true,
    createdAt: '2026-03-02T18:20:00.000Z',
  },
  {
    id: 'seed-ver-paris-1',
    promiseId: 'seed-paris-seine-swimming',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    verdict: 'kept',
    sourceUrl: 'https://www.paris.fr/en/pages/swimming-in-the-seine-is-open-to-the-public-31628',
    sourceTitle: 'Paris.fr — Three Public Seine Swimming Sites Opened',
    sourceDomain: 'paris.fr',
    note: 'Three supervised public swimming areas opened along the Seine with daily water-quality monitoring flags.',
    isPublic: true,
    createdAt: '2026-06-12T08:15:00.000Z',
  },
  {
    id: 'seed-ver-seattle-1',
    promiseId: 'seed-seattle-vision-zero',
    ownerId: 'system_seed',
    authorName: 'Kept Civic Desk',
    verdict: 'broken',
    sourceUrl: 'https://www.seattle.gov/transportation/projects-and-programs/safety-first/vision-zero',
    sourceTitle: 'SDOT Vision Zero Progress Report — Fatalities Above Baseline',
    sourceDomain: 'seattle.gov',
    note: 'Annual SDOT safety reviews documented that traffic fatalities rose above the 2015 baseline despite corridor redesigns, putting the 2030 zero-death target off track.',
    isPublic: true,
    createdAt: '2026-08-01T09:50:00.000Z',
  },
];

async function seedDatabaseIfEmpty() {
  try {
    const existing = await db.collection('promises').limit(1).get();
    if (!existing.empty) {
      return;
    }
    const batch = db.batch();
    for (const item of SEED_PROMISES) {
      const { id, ...docData } = item;
      batch.set(db.collection('promises').doc(id), docData);
    }
    for (const ver of SEED_VERIFICATIONS) {
      const { id, ...docData } = ver;
      batch.set(db.collection('verifications').doc(id), docData);
    }
    await batch.commit();
    console.log(`Seeded ${SEED_PROMISES.length} civic promises into Firestore (${firebaseConfig.firestoreDatabaseId}).`);
  } catch (err) {
    console.error('Initial Firestore seed check skipped or failed:', err?.message || err);
  }
}

const app = express();
app.use(express.json({ limit: '64kb' }));

app.get('/api/health', (_req, res) => {
  res.json({ ok: true, service: 'kept' });
});

app.post('/api/promises/:promiseId/endorse', async (req, res) => {
  try {
    const authHeader = req.headers.authorization || '';
    if (!authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ error: 'Missing Bearer ID token.' });
    }

    const idToken = authHeader.slice('Bearer '.length).trim();
    const decoded = await adminAuth.verifyIdToken(idToken);
    const uid = decoded.uid;

    const promiseId = String(req.params.promiseId || '').trim();
    if (!promiseId || promiseId.length > 128 || /[/\\]/.test(promiseId)) {
      return res.status(400).json({ error: 'Invalid promiseId.' });
    }

    const promiseRef = db.collection('promises').doc(promiseId);
    const endorsementId = `${promiseId}_${uid}`;
    const endorsementRef = db.collection('endorsements').doc(endorsementId);

    const result = await db.runTransaction(async (tx) => {
      const [promiseSnap, endorsementSnap] = await Promise.all([
        tx.get(promiseRef),
        tx.get(endorsementRef),
      ]);

      if (!promiseSnap.exists) {
        return { notFound: true };
      }

      const currentCount = Number(promiseSnap.data()?.endorseCount || 0);

      if (endorsementSnap.exists) {
        tx.delete(endorsementRef);
        const nextCount = Math.max(0, currentCount - 1);
        tx.update(promiseRef, {
          endorseCount: nextCount,
          updatedAt: new Date().toISOString(),
        });
        return { endorsed: false, endorseCount: nextCount };
      }

      tx.set(endorsementRef, {
        promiseId,
        ownerId: uid,
        createdAt: new Date().toISOString(),
      });
      tx.update(promiseRef, {
        endorseCount: FieldValue.increment(1),
        updatedAt: new Date().toISOString(),
      });
      return { endorsed: true, endorseCount: currentCount + 1 };
    });

    if (result.notFound) {
      return res.status(404).json({ error: 'Promise not found.' });
    }

    return res.json(result);
  } catch (err) {
    console.error('Endorse endpoint error:', err);
    if (err?.code && String(err.code).startsWith('auth/')) {
      return res.status(401).json({ error: 'Invalid or expired authentication token.' });
    }
    return res.status(500).json({ error: 'Failed to update endorsement.' });
  }
});

const distDir = path.join(__dirname, 'dist');
if (fs.existsSync(distDir)) {
  app.use(express.static(distDir, { maxAge: '1h' }));
  app.get('/{*splat}', (_req, res) => {
    res.sendFile(path.join(distDir, 'index.html'));
  });
}

const port = Number(process.env.PORT) || 8080;
const host = process.env.K_SERVICE ? '0.0.0.0' : '127.0.0.1';

app.listen(port, host, () => {
  console.log(`Kept listening on http://localhost:${port}`);
  seedDatabaseIfEmpty();
});

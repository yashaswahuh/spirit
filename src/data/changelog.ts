export interface ChangelogEntry {
  version: string;
  date: string;
  title: string;
  highlights: string[];
}

export interface OpenSourceCredit {
  name: string;
  license: string;
  description: string;
  url: string;
}

export const CHANGELOG_ENTRIES: ChangelogEntry[] = [
  {
    version: 'v2.0.0',
    date: '2026-12-14',
    title: 'Native Kotlin Android & Material 3 Expressive',
    highlights: [
      'Rebuilt the Android app natively in Kotlin + Jetpack Compose + Room (no Capacitor WebView)',
      'Added Material 3 Expressive UI revamp across Web and Android with new academic icon, fluid animations, and Classic UI toggle',
      'Improved What-If Bunk Planner, Catch-Up unmarked periods sync, and empty-state guidance',
      'Added in-app GitHub Releases APK self-updater with SHA-256 verification and Open-Source Credits',
    ],
  },
  {
    version: 'v1.0.7',
    date: '2026-10-28',
    title: 'Tasks, Exams & PDF Reports',
    highlights: [
      'Added Tasks & Exams tracker with exam-day timetable collision policies',
      'Added official PDF attendance reports and .ics calendar export with alarms',
      'Added deterministic SHA-256 verification for live updates',
    ],
  },
  {
    version: 'v1.0.6',
    date: '2026-10-18',
    title: 'Resilient Update CDN & Mirrors',
    highlights: [
      'Switched live update manifest and bundle delivery to redirect-free CDN endpoints',
      'Improved checksum verification and fallback mirror recovery',
    ],
  },
  {
    version: 'v1.0.4',
    date: '2026-10-12',
    title: 'Split Theory/Lab & Saturday Rules',
    highlights: [
      'Added independent Theory & Lab attendance tracking for integrated courses',
      'Added automatic Saturday attendance reconciliation when changing Saturday rules',
    ],
  },
  {
    version: 'v1.0.1',
    date: '2026-10-07',
    title: 'Initial Local-First Release',
    highlights: [
      'Launched 100% offline-first attendance tracker, weekly timetable, What-If simulator, and SGPA/CGPA engine',
    ],
  },
];

export const OPEN_SOURCE_CREDITS: OpenSourceCredit[] = [
  {
    name: 'Material 3 Expressive & Material Color Utilities',
    license: 'Apache-2.0',
    description: 'Dynamic HCT color palettes, tonal surface hierarchy, and expressive shape/motion system by Google.',
    url: 'https://github.com/material-foundation/material-color-utilities',
  },
  {
    name: 'Lucide Icons',
    license: 'ISC',
    description: 'Clean open-source vector icon library used across the web interface.',
    url: 'https://lucide.dev',
  },
  {
    name: 'Plus Jakarta Sans',
    license: 'SIL OFL 1.1',
    description: 'Geometric display and body typography for expressive readability.',
    url: 'https://github.com/tokotype/PlusJakartaSans',
  },
  {
    name: 'React, Tailwind CSS & Dexie.js',
    license: 'MIT / Apache-2.0',
    description: 'Reactive UI, utility styling, and local-first IndexedDB persistence on the web.',
    url: 'https://dexie.org',
  },
];

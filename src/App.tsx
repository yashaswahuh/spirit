import React, { useState, useEffect } from 'react';
import { HashRouter, Routes, Route, useNavigate, useLocation } from 'react-router-dom';
import { useLiveQuery } from 'dexie-react-hooks';
import { db } from './db/dexie';
import { ErrorBoundary } from './components/common/ErrorBoundary';
import { PwaReloadPrompt } from './components/common/PwaReloadPrompt';
import { I18nProvider } from './i18n';
import { AppShell } from './components/layout/AppShell';
import { NavTab } from './components/layout/BottomNav';
import { OnboardingWizard } from './components/onboarding/OnboardingWizard';
import { LoadingSpinner } from './components/common/LoadingSpinner';

// Route-level code splitting via React.lazy
const HomeScreen = React.lazy(() => import('./screens/HomeScreen').then(m => ({ default: m.HomeScreen })));
const AttendanceScreen = React.lazy(() => import('./screens/AttendanceScreen').then(m => ({ default: m.AttendanceScreen })));
const TimetableScreen = React.lazy(() => import('./screens/TimetableScreen').then(m => ({ default: m.TimetableScreen })));
const GradesScreen = React.lazy(() => import('./screens/GradesScreen').then(m => ({ default: m.GradesScreen })));
const MoreScreen = React.lazy(() => import('./screens/MoreScreen').then(m => ({ default: m.MoreScreen })));
const TasksScreen = React.lazy(() => import('./screens/TasksScreen').then(m => ({ default: m.TasksScreen })));
import {
  ThemePreference,
  getThemePreference,
  setThemePreference,
  applyTheme,
  getEffectiveThemeIsDark,
  applyAccent,
  applyUiStyle,
  useUiStyle,
} from './utils/preferences';
import { SemesterSwitcherModal } from './components/timetable/SemesterSwitcherModal';

const MainApp: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();

  // Dark mode state with system preference support
  const [themePref, setThemePrefState] = useState<ThemePreference>(getThemePreference);
  const [isDark, setIsDark] = useState<boolean>(() => getEffectiveThemeIsDark());
  const [isSemesterSwitcherOpen, setIsSemesterSwitcherOpen] = useState(false);
  const uiStyle = useUiStyle();

  useEffect(() => {
    applyAccent();
    applyUiStyle();
  }, []);

  useEffect(() => {
    const effectiveDark = applyTheme(themePref);
    setIsDark(effectiveDark);

    // If preference is 'system', listen to system dark mode changes
    if (themePref === 'system' && typeof window !== 'undefined' && window.matchMedia) {
      const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
      const handleChange = (e: MediaQueryListEvent) => {
        setIsDark(e.matches);
        if (e.matches) {
          document.documentElement.classList.add('dark');
        } else {
          document.documentElement.classList.remove('dark');
        }
      };
      mediaQuery.addEventListener('change', handleChange);
      return () => mediaQuery.removeEventListener('change', handleChange);
    }
  }, [themePref]);

  const handleToggleTheme = () => {
    const nextPref: ThemePreference = isDark ? 'light' : 'dark';
    setThemePreference(nextPref);
    setThemePrefState(nextPref);
  };

  // Check if profile exists
  const profiles = useLiveQuery(() => db.profile.filter(p => p.deleted_at === null).toArray());
  const activeTerm = useLiveQuery(() => db.term.filter(t => t.deleted_at === null && t.status === 'ongoing').first());

  // Determine current active tab from hash path
  const currentPath = location.pathname.replace(/^\//, '') || 'home';
  const validTabs: NavTab[] = ['home', 'attendance', 'timetable', 'tasks', 'grades', 'more'];
  const activeTab: NavTab = validTabs.includes(currentPath as NavTab)
    ? (currentPath as NavTab)
    : 'home';

  const handleTabChange = (tab: NavTab) => {
    navigate(`/${tab}`);
  };

  // Header titles
  const getHeaderInfo = () => {
    switch (activeTab) {
      case 'attendance':
        return { title: 'Attendance', subtitle: activeTerm?.name };
      case 'timetable':
        return { title: 'Timetable', subtitle: 'Weekly Schedule' };
      case 'tasks':
        return { title: 'Tasks & Exams', subtitle: 'Assignments & Deadlines' };
      case 'grades':
        return { title: 'Grades', subtitle: 'Academic Performance' };
      case 'more':
        return { title: 'More', subtitle: 'Settings & Data' };
      case 'home':
      default:
        return { title: 'Spirit', subtitle: activeTerm?.name || 'Dashboard' };
    }
  };

  const headerInfo = getHeaderInfo();

  // If query is in-flight (Dexie initializing)
  if (profiles === undefined) {
    return (
      <div
        className={`min-h-screen flex items-center justify-center ${
          uiStyle === 'expressive' ? 'bg-[var(--md-surface)]' : 'bg-gray-50 dark:bg-gray-950'
        }`}
      >
        <div
          className={`animate-spin rounded-full h-8 w-8 border-b-2 ${
            uiStyle === 'expressive' ? 'border-[var(--md-primary)]' : 'border-indigo-600'
          }`}
        />
      </div>
    );
  }

  // If no profile exists yet, show Onboarding Wizard
  if (profiles.length === 0) {
    return <OnboardingWizard onComplete={() => navigate('/home')} />;
  }

  return (
    <>
      <AppShell
        activeTab={activeTab}
        onTabChange={handleTabChange}
        title={headerInfo.title}
        subtitle={headerInfo.subtitle}
        isDark={isDark}
        onToggleTheme={handleToggleTheme}
        termName={activeTerm?.name}
        onOpenSemesterSwitcher={() => setIsSemesterSwitcherOpen(true)}
      >
        <React.Suspense fallback={<LoadingSpinner message="Loading..." size="lg" className="min-h-[50vh]" />}>
          <Routes>
            <Route
              path="/"
              element={
                <HomeScreen
                  onNavigateToAttendance={() => handleTabChange('attendance')}
                  onNavigateToTasks={() => handleTabChange('tasks')}
                />
              }
            />
            <Route
              path="/home"
              element={
                <HomeScreen
                  onNavigateToAttendance={() => handleTabChange('attendance')}
                  onNavigateToTasks={() => handleTabChange('tasks')}
                />
              }
            />
            <Route path="/attendance" element={<AttendanceScreen />} />
            <Route path="/timetable" element={<TimetableScreen />} />
            <Route path="/tasks" element={<TasksScreen />} />
            <Route path="/grades" element={<GradesScreen />} />
            <Route
              path="/more"
              element={
                <MoreScreen
                  isDark={isDark}
                  themePref={themePref}
                  onThemePrefChange={p => {
                    setThemePreference(p);
                    setThemePrefState(p);
                  }}
                  onToggleTheme={handleToggleTheme}
                  onResetApp={() => navigate('/')}
                />
              }
            />
          </Routes>
        </React.Suspense>
      </AppShell>

      <SemesterSwitcherModal
        isOpen={isSemesterSwitcherOpen}
        onClose={() => setIsSemesterSwitcherOpen(false)}
      />
    </>
  );
};

export const App: React.FC = () => {
  return (
    <ErrorBoundary>
      <I18nProvider>
        <HashRouter>
          <MainApp />
          <PwaReloadPrompt />
        </HashRouter>
      </I18nProvider>
    </ErrorBoundary>
  );
};

export default App;

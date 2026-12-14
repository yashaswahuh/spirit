import React, { useState, useEffect } from 'react';
import { useLiveQuery } from 'dexie-react-hooks';
import { Plus, Search, Filter, CalendarCheck, Sparkles, LayoutGrid, CalendarDays, FileText, RotateCcw, AlertCircle, X } from 'lucide-react';
import { db } from '../db/dexie';
import { Course, AttendanceStatus } from '../types';
import { computeCourseAttendanceStats, countUnmarkedClasses } from '../engine/attendance';
import { countRemainingScheduledClasses, calculateAttendanceProjection } from '../engine/projection';
import { CourseAttendanceCard } from '../components/attendance/CourseAttendanceCard';
import { TasksTrackerModal } from '../components/tasks/TasksTrackerModal';
import { SubjectModal } from '../components/attendance/SubjectModal';
import { DayPickerView } from '../components/attendance/DayPickerView';
import { CatchUpModal } from '../components/attendance/CatchUpModal';
import { WhatIfModal } from '../components/attendance/WhatIfModal';
import { CourseCalendarModal } from '../components/attendance/CourseCalendarModal';
import { AttendanceReportModal } from '../components/attendance/AttendanceReportModal';
import { ClearAttendanceModal } from '../components/attendance/ClearAttendanceModal';
import { createCourse, updateCourse, deleteCourse } from '../db/repositories/course.repo';
import { markAttendance, deleteAttendanceRecord, syncAllCoursesAttendanceWeights, reconcileSaturdayAttendanceRecords } from '../db/repositories/attendance.repo';
import { PageContainer } from '../components/layout/PageContainer';
import { getLabAttendanceRule, useUiStyle } from '../utils/preferences';
import { timeToMinutes, resolveDaySchedule, resolveSlotAttendanceWeight, calculateCourseMaxConductedTillDate } from '../engine/timetable';

export const AttendanceScreen: React.FC = () => {
  const profile = useLiveQuery(() => db.profile.filter(p => p.deleted_at === null).first());
  const activeTerm = useLiveQuery(() => db.term.filter(t => t.deleted_at === null && t.status === 'ongoing').first());
  const courses = useLiveQuery(() => db.course.filter(c => c.deleted_at === null).toArray()) || [];
  const records = useLiveQuery(() => db.attendance_record.filter(r => r.deleted_at === null).toArray()) || [];
  const slots = useLiveQuery(() => db.timetable_slot.filter(s => s.deleted_at === null).toArray()) || [];
  const versions = useLiveQuery(() => db.timetable_version.filter(v => v.deleted_at === null).toArray()) || [];
  const overrides = useLiveQuery(() => db.timetable_override.filter(o => o.deleted_at === null).toArray()) || [];
  const calendarEvents = useLiveQuery(() => db.calendar_event.filter(e => e.deleted_at === null).toArray()) || [];
  const tasks = useLiveQuery(() => db.task.filter(t => t.deleted_at === null).toArray()) || [];
  const [isTasksModalOpen, setIsTasksModalOpen] = useState(false);
  const [tasksCourseFilter, setTasksCourseFilter] = useState<string | null>(null);

  // Tab View: Subjects Grid vs Date-Picker Day View
  const [activeTab, setActiveTab] = useState<'subjects' | 'day_log'>('subjects');

  // Modals state
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingCourse, setEditingCourse] = useState<Course | undefined>();
  const [calendarCourse, setCalendarCourse] = useState<Course | undefined>();
  const [isCatchUpOpen, setIsCatchUpOpen] = useState(false);
  const [isWhatIfOpen, setIsWhatIfOpen] = useState(false);
  const [isReportOpen, setIsReportOpen] = useState(false);
  const [isClearAttendanceOpen, setIsClearAttendanceOpen] = useState(false);
  const [clearInitialCourseId, setClearInitialCourseId] = useState<string | null>(null);

  // In-app Notification / Toast (auto-dismissing)
  const [notification, setNotification] = useState<{ message: string; type: 'info' | 'warning' } | null>(null);

  const showNotification = (message: string, type: 'info' | 'warning' = 'info') => {
    setNotification({ message, type });
  };

  useEffect(() => {
    if (notification) {
      const timer = setTimeout(() => setNotification(null), 3500);
      return () => clearTimeout(timer);
    }
  }, [notification]);

  // Search & Filter
  const [searchQuery, setSearchQuery] = useState('');
  const [filterMode, setFilterMode] = useState<'all' | 'danger' | 'safe'>('all');

  const defaultThreshold = profile?.default_attendance_threshold || 75;
  const todayStr = new Date().toISOString().slice(0, 10);

  // Unmarked classes count in past
  const unmarkedCount = countUnmarkedClasses({
    startDate: activeTerm?.start_date || todayStr,
    endDate: todayStr,
    slots,
    versions,
    overrides,
    calendarEvents,
    records,
    courses,
    workingDays: activeTerm?.working_days || [1, 2, 3, 4, 5, 6],
    saturdayRule: activeTerm?.saturday_rule,
  });

  // Compute stats and projections for all courses
  const courseItems = courses.map(course => {
    const courseRecords = records.filter(r => r.course_id === course.id);
    const threshold = course.attendance_threshold_override || defaultThreshold;

    const stats = computeCourseAttendanceStats(
      courseRecords,
      {
        medical_counts_as_present: course.medical_counts_as_present,
        duty_leave_counts_as_present: course.duty_leave_counts_as_present,
      },
      threshold,
      {
        initialAttended: course.initial_attended,
        initialConducted: course.initial_conducted,
        trackingStartDate: course.tracking_start_date,
        slots,
        courseType: course.type,
        labAttendanceRule: course.lab_attendance_rule,
        globalLabRule: getLabAttendanceRule(),
        saturdayRule: activeTerm?.saturday_rule,
        splitAttendance: course.split_attendance,
        initialTheoryAttended: course.initial_theory_attended,
        initialTheoryConducted: course.initial_theory_conducted,
        initialLabAttended: course.initial_lab_attended,
        initialLabConducted: course.initial_lab_conducted,
        labThreshold: course.lab_attendance_threshold_override || undefined,
      }
    );

    const remainingClasses = activeTerm?.end_date && todayStr <= activeTerm.end_date
      ? countRemainingScheduledClasses(
          course.id,
          todayStr,
          activeTerm.end_date,
          slots,
          calendarEvents,
          {
            versions,
            overrides,
            workingDays: activeTerm.working_days || [1, 2, 3, 4, 5, 6],
          }
        )
      : 0;

    const proj = calculateAttendanceProjection({
      attended: stats.attended,
      conducted: stats.conducted,
      threshold,
      remainingClasses,
    });

    return {
      course,
      stats,
      projection: {
        bestCase: proj.best_case_percentage,
        worstCase: proj.worst_case_percentage,
        remainingClasses,
        classesNeeded: proj.classes_needed_to_finish_at_threshold,
      },
    };
  });

  // Filter and search
  const filteredItems = courseItems.filter(({ course, stats }) => {
    const matchesSearch =
      course.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
      course.code.toLowerCase().includes(searchQuery.toLowerCase());

    if (!matchesSearch) return false;
    if (filterMode === 'danger') return stats.is_in_danger;
    if (filterMode === 'safe') return !stats.is_in_danger && stats.conducted > 0;
    return true;
  });

  const handleSaveCourse = async (data: any) => {
    if (!activeTerm) return;

    if (editingCourse) {
      await updateCourse(editingCourse.id, data);
    } else {
      await createCourse({
        ...data,
        term_id: activeTerm.id,
        counts_toward_gpa: data.type !== 'audit',
      });
    }
    setEditingCourse(undefined);
  };

  // Sync existing attendance weights and reconcile Saturday rules across all courses on mount
  useEffect(() => {
    syncAllCoursesAttendanceWeights().catch(() => {});
    reconcileSaturdayAttendanceRecords(activeTerm?.id).catch(() => {});
  }, [activeTerm?.id]);

  const handleMarkCourse = async (
    courseId: string,
    status: AttendanceStatus,
    componentType?: 'theory' | 'lab'
  ) => {
    const course = courses.find(c => c.id === courseId);
    if (!course) return;

    const globalLabRule = getLabAttendanceRule();
    const effectiveLabRule = course?.lab_attendance_rule || globalLabRule;

    const courseSlots = slots.filter(s => s.course_id === courseId);
    const isCourseLab = course?.type === 'lab';
    const targetComp = componentType || (isCourseLab ? 'lab' : 'theory');

    // Find any multi-period slot for this course
    const multiSlot = courseSlots.find(s => {
      const diffMins = (s.start_time && s.end_time)
        ? timeToMinutes(s.end_time) - timeToMinutes(s.start_time)
        : 0;
      return (s.weight && s.weight > 1) || s.component_type === 'lab' || diffMins >= 90;
    });

    let weight = 1;
    if (effectiveLabRule === 'single_session') {
      weight = 1;
    } else {
      if (course?.type === 'theory_and_lab') {
        if (targetComp === 'lab') {
          weight = multiSlot?.weight && multiSlot.weight > 1 ? multiSlot.weight : 2;
        } else {
          weight = 1;
        }
      } else if (multiSlot) {
        weight = multiSlot.weight && multiSlot.weight > 1 ? multiSlot.weight : 2;
      } else if (isCourseLab) {
        weight = 2;
      } else {
        weight = 1;
      }
    }

    // Check today's schedule for this course
    const todayRes = resolveDaySchedule({
      date: todayStr,
      versions,
      slots,
      calendarEvents,
      overrides,
      workingDays: activeTerm?.working_days || [1, 2, 3, 4, 5, 6],
      saturdayRule: activeTerm?.saturday_rule,
      courses,
      labAttendanceRule: globalLabRule,
    });

    const courseTodaySlots = todayRes.slots.filter(s => s.course_id === courseId);
    const courseRecordsToday = records.filter(
      r => r.course_id === courseId && r.date === todayStr && !r.deleted_at
    );

    // Compute current stats for dialog preview
    const courseStats = computeCourseAttendanceStats(
      records.filter(r => r.course_id === courseId),
      {
        medical_counts_as_present: course.medical_counts_as_present,
        duty_leave_counts_as_present: course.duty_leave_counts_as_present,
      },
      course.attendance_threshold_override || defaultThreshold,
      {
        initialAttended: course.initial_attended,
        initialConducted: course.initial_conducted,
        trackingStartDate: course.tracking_start_date,
        slots,
        courseType: course.type,
        labAttendanceRule: course.lab_attendance_rule,
        globalLabRule,
        saturdayRule: activeTerm?.saturday_rule,
        splitAttendance: course.split_attendance,
        initialTheoryAttended: course.initial_theory_attended,
        initialTheoryConducted: course.initial_theory_conducted,
        initialLabAttended: course.initial_lab_attended,
        initialLabConducted: course.initial_lab_conducted,
        labThreshold: course.lab_attendance_threshold_override || undefined,
      }
    );

    // Guard: Prevent excessive sessions on a single date (cap at 3)
    if (courseRecordsToday.length >= 3) {
      alert(`Maximum 3 sessions can be recorded for ${course.name} on a single date. Please check your timetable or edit subject details.`);
      return;
    }

    const maxConductedTillToday = calculateCourseMaxConductedTillDate({
      course,
      dateStr: todayStr,
      termStartDate: activeTerm?.start_date || todayStr,
      versions,
      slots,
      calendarEvents,
      overrides,
      workingDays: activeTerm?.working_days || [1, 2, 3, 4, 5, 6],
      saturdayRule: activeTerm?.saturday_rule,
      courses,
      globalLabRule,
      existingConducted: courseStats.conducted,
    });

    // Case 1: Course has scheduled slots on today's timetable
    if (courseTodaySlots.length > 0) {
      // Find first unmarked scheduled slot for today
      const unmarkedSlot = courseTodaySlots.find(s => {
        if (targetComp && s.component_type && s.component_type !== targetComp) return false;
        return !records.some(r => r.course_id === courseId && r.date === todayStr && r.slot_id === s.slot_id && !r.deleted_at);
      });

      if (unmarkedSlot && unmarkedSlot.slot_id) {
        // Mark the scheduled slot
        const slotDef = slots.find(s => s.id === unmarkedSlot.slot_id);
        const slotWeight = resolveSlotAttendanceWeight(slotDef || (unmarkedSlot as any), course, globalLabRule);
        await markAttendance({
          course_id: courseId,
          date: todayStr,
          status,
          slot_id: unmarkedSlot.slot_id,
          weight: slotWeight,
          component_type: unmarkedSlot.component_type || targetComp,
        });
        return;
      }

      // All scheduled slots for today are marked!
      // If there is a record today and user clicked a DIFFERENT status, update that record without inflating count!
      if (courseRecordsToday.length > 0 && courseRecordsToday[0].status !== status) {
        await markAttendance({
          course_id: courseId,
          date: todayStr,
          status,
          slot_id: courseRecordsToday[0].slot_id,
          weight: courseRecordsToday[0].weight || weight,
          component_type: targetComp,
          createNew: false,
        });
        return;
      }

      // If user clicked the SAME status, do not inflate! Warn user.
      showNotification(
        `${course.name} is already marked ${courseRecordsToday[0]?.status || status} for today. All ${maxConductedTillToday} lectures conducted till today are recorded.`
      );
      return;
    }

    // Case 2: No scheduled slots on today's timetable
    const hasAnySlots = slots.some(s => s.course_id === courseId);
    if (hasAnySlots) {
      // Course has timetable slots on other days, but NONE today.
      // Do not allow creating phantom lectures on unscheduled days!
      showNotification(
        `No lecture is scheduled for ${course.name} today. Total conducted lectures till today is ${courseStats.conducted}.`
      );
      return;
    }

    // Case 3: Course does not use timetable slots at all
    // If already has a record today and clicked a DIFFERENT status: switch/correct it!
    if (courseRecordsToday.length > 0 && courseRecordsToday[0].status !== status) {
      await markAttendance({
        course_id: courseId,
        date: todayStr,
        status,
        slot_id: courseRecordsToday[0].slot_id,
        weight: courseRecordsToday[0].weight || weight,
        component_type: targetComp,
        createNew: false,
      });
      return;
    }

    // If already has a record today and clicked the SAME status:
    if (courseRecordsToday.length > 0) {
      showNotification(
        `${course.name} is already marked ${status} for today. Total conducted lectures: ${courseStats.conducted}.`
      );
      return;
    }

    // If today has 0 records, but course already reached its maximum conducted limit:
    if (courseStats.conducted >= maxConductedTillToday && maxConductedTillToday > 0) {
      showNotification(
        `${course.name} has already reached its limit of ${maxConductedTillToday} conducted lectures till today.`
      );
      return;
    }

    // No timetable used and 0 records today: log 1st class for today directly!
    await markAttendance({
      course_id: courseId,
      date: todayStr,
      status,
      slot_id: null,
      weight,
      component_type: targetComp,
      createNew: true,
    });
  };

  const handleUndoCourseMark = async (courseId: string) => {
    const courseRecordsToday = records.filter(
      r => r.course_id === courseId && r.date === todayStr && !r.deleted_at
    );
    if (courseRecordsToday.length === 0) return;

    // Pick the most recently updated/created record today
    const sorted = [...courseRecordsToday].sort((a, b) => b.updated_at.localeCompare(a.updated_at));
    const target = sorted[0];
    await deleteAttendanceRecord(target.id);
  };

  const handleDeleteCourse = async (courseId: string) => {
    if (confirm('Are you sure you want to delete this subject? Past logs will be archived.')) {
      await deleteCourse(courseId);
    }
  };

  const isExpressive = useUiStyle() === 'expressive';

  return (
    <PageContainer maxWidth="xl" className="space-y-6 animate-fade-in">
      {/* Header Bar */}
      <div
        className={`flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 pb-3 ${
          isExpressive ? '' : 'border-b border-gray-100 dark:border-gray-800'
        }`}
      >
        <div>
          <h2
            className={`text-xl sm:text-2xl tracking-tight ${
              isExpressive
                ? 'font-extrabold text-[var(--md-on-surface)]'
                : 'font-black text-gray-900 dark:text-white'
            }`}
          >
            Attendance Management
          </h2>
          <p
            className={`text-xs sm:text-sm ${
              isExpressive ? 'text-[var(--md-on-surface-variant)]' : 'text-gray-500 dark:text-gray-400'
            }`}
          >
            {courses.length} subjects enrolled in {activeTerm?.name || 'Current Term'}
          </p>
        </div>

        {/* Global Action Buttons */}
        <div className="flex items-center gap-2 flex-wrap self-start sm:self-auto">
          {/* Catch Up Button */}
          <button
            type="button"
            onClick={() => setIsCatchUpOpen(true)}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold transition-all min-h-[42px] ${
              isExpressive
                ? `rounded-full m3-spring ${
                    unmarkedCount > 0
                      ? 'bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]'
                      : 'bg-[var(--md-surface-container-high)] text-[var(--md-on-surface)]'
                  }`
                : `rounded-xl border ${
                    unmarkedCount > 0
                      ? 'bg-amber-50 dark:bg-amber-950/40 border-amber-200 dark:border-amber-800 text-amber-700 dark:text-amber-300'
                      : 'bg-white dark:bg-gray-800 border-gray-200 dark:border-gray-700 text-gray-600 dark:text-gray-300 hover:bg-gray-50'
                  }`
            }`}
          >
            <CalendarCheck className="w-4 h-4 text-amber-600" />
            Catch Up
            {unmarkedCount > 0 && (
              <span className="px-1.5 py-0.2 rounded-full text-[10px] bg-amber-500 text-white font-black">
                {unmarkedCount}
              </span>
            )}
          </button>

          {/* What-If Planner */}
          <button
            type="button"
            onClick={() => setIsWhatIfOpen(true)}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold transition-all min-h-[42px] ${
              isExpressive
                ? 'rounded-full bg-[var(--md-surface-container-high)] text-[var(--md-primary)] m3-spring'
                : 'rounded-xl bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 text-indigo-600 dark:text-indigo-400 hover:bg-gray-50'
            }`}
          >
            <Sparkles className="w-4 h-4" />
            What-If Planner
          </button>

          {/* Attendance Report */}
          <button
            type="button"
            onClick={() => setIsReportOpen(true)}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold transition-all min-h-[42px] ${
              isExpressive
                ? 'rounded-full bg-[var(--md-surface-container-high)] text-[var(--md-on-surface)] m3-spring'
                : 'rounded-xl bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 text-emerald-600 dark:text-emerald-400 hover:bg-gray-50'
            }`}
          >
            <FileText className="w-4 h-4 text-emerald-500" />
            Report
          </button>

          {/* Clear Logs */}
          <button
            type="button"
            onClick={() => {
              setClearInitialCourseId(null);
              setIsClearAttendanceOpen(true);
            }}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold transition-all min-h-[42px] ${
              isExpressive
                ? 'rounded-full bg-[var(--md-error-container)] text-[var(--md-on-error-container)] m3-spring'
                : 'rounded-xl bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/30'
            }`}
            title="Clear logged attendance data without deleting subjects or timetable"
          >
            <RotateCcw className="w-4 h-4" />
            Clear Logs
          </button>

          {/* Add Subject */}
          {activeTab === 'subjects' && (
            <button
              onClick={() => {
                setEditingCourse(undefined);
                setIsModalOpen(true);
              }}
              className={`flex items-center justify-center gap-1.5 font-semibold text-xs sm:text-sm py-2 px-4 transition-all min-h-[42px] ${
                isExpressive
                  ? 'rounded-full bg-[var(--md-primary)] text-[var(--md-on-primary)] m3-spring shadow-sm'
                  : 'rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white shadow-md shadow-indigo-200 dark:shadow-none'
              }`}
            >
              <Plus className="w-4 h-4" />
              Add Subject
            </button>
          )}
        </div>
      </div>

      {/* Main Mode Switcher: Subjects vs Day Log */}
      <div
        className={
          isExpressive
            ? 'inline-flex p-1 rounded-full bg-[var(--md-surface-container)] gap-1'
            : 'flex border-b border-gray-200 dark:border-gray-800'
        }
      >
        <button
          onClick={() => setActiveTab('subjects')}
          className={
            isExpressive
              ? `px-4 py-2 rounded-full text-xs sm:text-sm font-bold flex items-center gap-2 transition-all m3-spring cursor-pointer ${
                  activeTab === 'subjects'
                    ? 'bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)] shadow-xs'
                    : 'text-[var(--md-on-surface-variant)] hover:text-[var(--md-on-surface)]'
                }`
              : `pb-3 px-4 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-colors ${
                  activeTab === 'subjects'
                    ? 'border-indigo-600 text-indigo-600 dark:text-indigo-400'
                    : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400'
                }`
          }
        >
          <LayoutGrid className="w-4 h-4" />
          Subjects Overview ({courses.length})
        </button>

        <button
          onClick={() => setActiveTab('day_log')}
          className={
            isExpressive
              ? `px-4 py-2 rounded-full text-xs sm:text-sm font-bold flex items-center gap-2 transition-all m3-spring cursor-pointer ${
                  activeTab === 'day_log'
                    ? 'bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)] shadow-xs'
                    : 'text-[var(--md-on-surface-variant)] hover:text-[var(--md-on-surface)]'
                }`
              : `pb-3 px-4 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-colors ${
                  activeTab === 'day_log'
                    ? 'border-indigo-600 text-indigo-600 dark:text-indigo-400'
                    : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400'
                }`
          }
        >
          <CalendarDays className="w-4 h-4" />
          Day-by-Day Log
        </button>
      </div>

      {/* Content depending on active tab */}
      {activeTab === 'day_log' ? (
        <DayPickerView />
      ) : (
        <>
          {/* Search and Filters Bar */}
          <div className="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
            <div className="relative flex-1 max-w-md">
              <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400" />
              <input
                type="text"
                placeholder="Search subjects by name or code..."
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                className="w-full pl-9 pr-4 py-2.5 text-xs sm:text-sm rounded-xl border border-gray-200 dark:border-gray-800 bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 min-h-[40px]"
              />
            </div>

            <div className="flex items-center gap-1.5 text-xs flex-wrap">
              <Filter className="w-3.5 h-3.5 text-gray-400 mr-1 hidden sm:inline-block" />
              <button
                onClick={() => setFilterMode('all')}
                className={`px-3 py-2 rounded-xl font-semibold transition-all min-h-[38px] ${
                  filterMode === 'all'
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white'
                }`}
              >
                All ({courseItems.length})
              </button>
              <button
                onClick={() => setFilterMode('danger')}
                className={`px-3 py-2 rounded-xl font-semibold transition-all min-h-[38px] ${
                  filterMode === 'danger'
                    ? 'bg-rose-600 text-white shadow-sm'
                    : 'bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white'
                }`}
              >
                Danger ({courseItems.filter(i => i.stats.is_in_danger).length})
              </button>
              <button
                onClick={() => setFilterMode('safe')}
                className={`px-3 py-2 rounded-xl font-semibold transition-all min-h-[38px] ${
                  filterMode === 'safe'
                    ? 'bg-emerald-600 text-white shadow-sm'
                    : 'bg-white dark:bg-gray-900 border border-gray-200 dark:border-gray-800 text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-white'
                }`}
              >
                Safe ({courseItems.filter(i => !i.stats.is_in_danger && i.stats.conducted > 0).length})
              </button>
            </div>
          </div>

          {/* Courses Responsive Grid */}
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4 sm:gap-6">
            {filteredItems.length === 0 ? (
              <div className="col-span-full bg-white dark:bg-gray-900 rounded-3xl p-12 text-center border border-gray-100 dark:border-gray-800 space-y-3">
                <p className="text-sm text-gray-500 dark:text-gray-400">
                  No subjects found matching your criteria.
                </p>
                <button
                  onClick={() => {
                    setEditingCourse(undefined);
                    setIsModalOpen(true);
                  }}
                  className="inline-flex items-center gap-1.5 text-xs font-bold text-indigo-600 dark:text-indigo-400 hover:underline"
                >
                  <Plus className="w-3.5 h-3.5" />
                  Add your first subject
                </button>
              </div>
            ) : (
              filteredItems.map(({ course, stats, projection }) => {
                const courseSlots = slots.filter(s => s.course_id === course.id);
                const multiSlot = courseSlots.find(s => {
                  const diffMins = (s.start_time && s.end_time)
                    ? timeToMinutes(s.end_time) - timeToMinutes(s.start_time)
                    : 0;
                  return (s.weight && s.weight > 1) || s.component_type === 'lab' || diffMins >= 90;
                });
                const globalLabRule = getLabAttendanceRule();
                const effectiveLabRule = course.lab_attendance_rule || globalLabRule;
                const naturalWeight = multiSlot?.weight && multiSlot.weight > 1 ? multiSlot.weight : (course.type === 'lab' ? 2 : 1);
                const subjectAttendancePoints = effectiveLabRule === 'single_session' ? 1 : naturalWeight;

                const todayRes = resolveDaySchedule({
                  date: todayStr,
                  versions,
                  slots,
                  calendarEvents,
                  overrides,
                  workingDays: activeTerm?.working_days || [1, 2, 3, 4, 5, 6],
                  saturdayRule: activeTerm?.saturday_rule,
                  courses,
                  labAttendanceRule: globalLabRule,
                });
                const courseTodaySlots = todayRes.slots.filter(s => s.course_id === course.id);
                const maxConductedTillToday = calculateCourseMaxConductedTillDate({
                  course,
                  dateStr: todayStr,
                  termStartDate: activeTerm?.start_date || todayStr,
                  versions,
                  slots,
                  calendarEvents,
                  overrides,
                  workingDays: activeTerm?.working_days || [1, 2, 3, 4, 5, 6],
                  saturdayRule: activeTerm?.saturday_rule,
                  courses,
                  globalLabRule,
                  existingConducted: stats.conducted,
                });

                return (
                  <CourseAttendanceCard
                    key={course.id}
                    course={course}
                    stats={stats}
                    todayRecords={records.filter(r => r.course_id === course.id && r.date === todayStr && !r.deleted_at)}
                    todaySlotsCount={courseTodaySlots.length}
                    maxConductedTillToday={maxConductedTillToday}
                    hasTimetable={courseSlots.length > 0}
                    projection={projection}
                    labAttendancePoints={subjectAttendancePoints}
                    onViewTasks={() => {
                      setTasksCourseFilter(course.id);
                      setIsTasksModalOpen(true);
                    }}
                    pendingTasksCount={tasks.filter(t => t.course_id === course.id && !t.done).length}
                    onMark={(status, component) => handleMarkCourse(course.id, status, component)}
                    onUndo={() => handleUndoCourseMark(course.id)}
                    onEdit={() => {
                      setEditingCourse(course);
                      setIsModalOpen(true);
                    }}
                    onDelete={() => handleDeleteCourse(course.id)}
                    onViewCalendar={() => setCalendarCourse(course)}
                    onClearAttendance={() => {
                      setClearInitialCourseId(course.id);
                      setIsClearAttendanceOpen(true);
                    }}
                  />
                );
              })
            )}
          </div>
        </>
      )}

      {/* Add / Edit Subject Modal */}
      <SubjectModal
        isOpen={isModalOpen}
        initialCourse={editingCourse}
        onClose={() => {
          setIsModalOpen(false);
          setEditingCourse(undefined);
        }}
        onSave={handleSaveCourse}
      />

      {/* Course Calendar & Heatmap Modal */}
      {calendarCourse && (
        <CourseCalendarModal
          isOpen={!!calendarCourse}
          course={calendarCourse}
          onClose={() => setCalendarCourse(undefined)}
        />
      )}

      {/* Catch-Up Modal */}
      <CatchUpModal
        isOpen={isCatchUpOpen}
        onClose={() => setIsCatchUpOpen(false)}
      />

      {/* What-If Planner Modal */}
      <WhatIfModal
        isOpen={isWhatIfOpen}
        onClose={() => setIsWhatIfOpen(false)}
        courses={courses}
        profileThreshold={defaultThreshold}
      />

      {/* Attendance Report Modal */}
      {isReportOpen && (
        <AttendanceReportModal
          isOpen={isReportOpen}
          onClose={() => setIsReportOpen(false)}
        />
      )}

      {/* Clear Attendance Modal */}
      {isClearAttendanceOpen && (
        <ClearAttendanceModal
          isOpen={isClearAttendanceOpen}
          onClose={() => {
            setIsClearAttendanceOpen(false);
            setClearInitialCourseId(null);
          }}
          initialCourseId={clearInitialCourseId}
        />
      )}

      {isTasksModalOpen && (
        <TasksTrackerModal
          isOpen={isTasksModalOpen}
          onClose={() => setIsTasksModalOpen(false)}
          courses={courses}
          initialCourseIdFilter={tasksCourseFilter}
        />
      )}

      {/* Floating In-App Toast Notification */}
      {notification && (
        <div className="fixed bottom-20 left-1/2 -translate-x-1/2 z-50 px-4 py-3 rounded-2xl bg-gray-900 text-white text-xs font-bold shadow-2xl flex items-center gap-2.5 border border-gray-700 animate-slide-up max-w-[90vw] sm:max-w-md">
          <AlertCircle className="w-4 h-4 text-amber-400 flex-shrink-0" />
          <span className="flex-1">{notification.message}</span>
          <button
            type="button"
            onClick={() => setNotification(null)}
            className="p-1 rounded-lg text-gray-400 hover:text-white transition-colors cursor-pointer"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}
    </PageContainer>
  );
};

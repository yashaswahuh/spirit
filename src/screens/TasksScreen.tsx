import React from 'react';
import { PageContainer } from '../components/layout/PageContainer';
import { TasksManager } from '../components/tasks/TasksManager';
import { useUiStyle } from '../utils/preferences';

export const TasksScreen: React.FC = () => {
  const isExpressive = useUiStyle() === 'expressive';
  return (
    <PageContainer maxWidth="xl">
      <div className="py-2 space-y-5">
        <div>
          <h2
            className={`text-xl sm:text-2xl tracking-tight ${
              isExpressive
                ? 'font-extrabold text-[var(--md-on-surface)]'
                : 'font-black text-gray-900 dark:text-white'
            }`}
          >
            Tasks, Exams & Schedules
          </h2>
          <p
            className={`text-xs sm:text-sm mt-0.5 ${
              isExpressive ? 'text-[var(--md-on-surface-variant)]' : 'text-gray-500 dark:text-gray-400'
            }`}
          >
            Keep track of homework assignments, quizzes, mid-sems, practicals, venues, and deadlines.
          </p>
        </div>

        <TasksManager isModalView={false} />
      </div>
    </PageContainer>
  );
};

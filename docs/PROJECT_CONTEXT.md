# MyOrbit — Project Context

## Overview
**MyOrbit** is a personal, offline-first Life OS combining habit tracking, task planning, study/career prep, goals, finance, health, learning, journaling, sleep/screen time, and cross-module analytics.

- **App Name:** MyOrbit
- **Package / Project ID:** `com.myorbit.app`
- **Platforms:** Android + Windows (Desktop)
- **Distribution:** Personal use (no ads, no subscriptions, no mandatory login)

## Tech Stack
- **Language:** Kotlin
- **UI Framework:** Compose Multiplatform (Material 3)
- **Build System:** Gradle (Kotlin DSL)
- **Database:** SQLDelight + SQLite (offline-first, shared queries in `commonMain`)
- **Architecture:** MVVM + Repository pattern
- **Dependency Injection:** Koin
- **Async:** Kotlin Coroutines & Flow

## Core Design Principles
1. **Privacy & Offline-First:** All data stays local by default; no external server required.
2. **Modular:** Ten independent feature modules connected through the Analytics module.
3. **Customizable:** Themes, accent colors, card styles, and rearrangeable dashboard cards.
4. **Cross-Device:** Independent local SQLite databases initially, with encrypted backup export/import.

## Navigation Structure
Five primary destinations:
1. **Home** — Daily overview and customizable dashboard
2. **Track** — Habits, tasks, routines, and focus timer
3. **Plan** — Calendar, goals, and scheduling
4. **Insights** — Cross-module analytics, heatmaps, and reports
5. **More** — Finance, health, learning, journal, sleep/screen time, settings

## Modules
1. Habits & Routines (Habstick + HabitNow features: numeric, duration, count, boolean, stacking)
2. Tasks & Daily Planning (subtasks, priorities, time blocking, Pomodoro)
3. Study & Career Development (subjects, DSA roadmap, projects, job applications)
4. Goals & Milestones (hierarchical goals linked to habits & tasks)
5. Personal Finance (income, expenses, budgets, savings goals — manual entry)
6. Health & Fitness (water, weight, workouts, nutrition, meditation)
7. Learning & Reading (books, reading sessions, courses, certificates)
8. Analytics & Progress (individual metrics, heatmaps, trends)
9. Journal & Mood (daily diary, mood, gratitude, reflections, app lock)
10. Sleep & Screen Time (manual sleep logs initially; Android Usage Access later)

## Current Milestone
- **Phase 1:** Foundation setup complete (KMP starter project created and running on Android/Desktop).
- **Next:** Design System (themes, colors, typography) + Bottom Navigation Shell + Home Dashboard UI.
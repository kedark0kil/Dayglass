import 'package:flutter/foundation.dart';
import '../models/entities.dart';
import '../models/enums.dart';
import 'backup_manager.dart';
import 'dayglass_db.dart';
import 'expense_csv_manager.dart';
import 'preferences.dart';

class CategoryTotal {
  final String displayName;
  final double total;
  final int count;

  const CategoryTotal({
    required this.displayName,
    required this.total,
    required this.count,
  });
}

class DayglassStore extends ChangeNotifier {
  final DayglassDatabase _db;
  DayglassPreferences prefs;

  bool isLoading = true;
  List<Goal> goals = [];
  List<Milestone> milestones = [];
  List<TaskItem> tasks = [];
  List<CalendarEvent> events = [];
  List<Expense> expenses = [];
  List<Account> accounts = [];
  List<Budget> budgets = [];
  List<FinanceCategory> financeCategories = [];
  List<Habit> habits = [];
  List<HabitCompletion> habitCompletions = [];
  List<Idea> ideas = [];
  List<NoteItem> notes = [];
  List<Reminder> reminders = [];

  DayglassStore({DayglassDatabase? db, DayglassPreferences? prefs})
      : _db = db ?? DayglassDatabase(),
        prefs = prefs ?? DayglassPreferences();

  Future<void> init() async {
    isLoading = true;
    notifyListeners();
    prefs = await DayglassPreferences.load();
    await reloadAll();
    isLoading = false;
    notifyListeners();
  }

  Future<void> reloadAll() async {
    goals = await _db.getGoals();
    milestones = await _db.getMilestones();
    tasks = await _db.getTasks();
    events = await _db.getEvents();
    expenses = await _db.getExpenses();
    accounts = await _db.getAccounts();
    budgets = await _db.getBudgets();
    financeCategories = await _db.getFinanceCategories();
    habits = await _db.getHabits();
    habitCompletions = await _db.getHabitCompletions();
    ideas = await _db.getIdeas();
    notes = await _db.getNotes();
    reminders = await _db.getReminders();
    notifyListeners();
  }

  // ---- Preferences ----
  Future<void> setThemeMode(ThemeModeOption mode) async {
    await prefs.setThemeMode(mode);
    notifyListeners();
  }

  Future<void> setCurrencySymbol(String symbol) async {
    await prefs.setCurrencySymbol(symbol);
    notifyListeners();
  }

  Future<void> setWeekStartDay(WeekStartDay day) async {
    await prefs.setWeekStartDay(day);
    notifyListeners();
  }

  Future<void> setDateFormat(DateFormatOption option) async {
    await prefs.setDateFormat(option);
    notifyListeners();
  }

  // ---- Helpers ----
  String formatMoney(double amount) => '${prefs.currencySymbol}${amount.toStringAsFixed(2)}';

  bool isHabitDone(int habitId, int epochDay) => habitCompletions
      .any((hc) => hc.habitId == habitId && hc.dateEpochDay == epochDay);

  int habitStreak(int habitId) {
    final today = todayEpochDay();
    var streak = 0;
    var cursor = isHabitDone(habitId, today) ? today : today - 1;
    while (isHabitDone(habitId, cursor)) {
      streak++;
      cursor--;
    }
    return streak;
  }

  /// Case-insensitive category grouping matching ExpensesViewModel audit fix.
  static List<CategoryTotal> summarizeCategories(List<Expense> items) {
    final Map<String, ({String label, double sum, int count})> buckets = {};
    for (final e in items) {
      if (e.transactionType != 'EXPENSE') continue;
      final trimmed = e.category.trim().isEmpty ? 'Other' : e.category.trim();
      final key = trimmed.toLowerCase();
      final existing = buckets[key];
      if (existing == null) {
        buckets[key] = (label: trimmed, sum: e.amount, count: 1);
      } else {
        buckets[key] = (
          label: existing.label,
          sum: existing.sum + e.amount,
          count: existing.count + 1,
        );
      }
    }
    final list = buckets.values
        .map((v) => CategoryTotal(displayName: v.label, total: v.sum, count: v.count))
        .toList();
    list.sort((a, b) => b.total.compareTo(a.total));
    return list;
  }

  // ---- Tasks ----
  Future<void> saveTask(TaskItem task) async {
    if (task.id == 0) {
      await _db.insert('tasks', task.toDbMap(includeId: false));
    } else {
      await _db.updateById('tasks', task.id, task.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> toggleTask(TaskItem task) async {
    final next = !task.isCompleted;
    await _db.updateById(
      'tasks',
      task.id,
      task
          .copyWith(
            isCompleted: next,
            completedAtMillis: next ? DateTime.now().millisecondsSinceEpoch : null,
            clearCompletedAt: !next,
          )
          .toDbMap(includeId: false),
    );
    await reloadAll();
  }

  Future<void> deleteTask(int id) async {
    await _db.deleteById('tasks', id);
    await reloadAll();
  }

  // ---- Expenses & Budgets ----
  Future<void> saveExpense(Expense expense) async {
    if (expense.id == 0) {
      await _db.insert('expenses', expense.toDbMap(includeId: false));
    } else {
      await _db.updateById('expenses', expense.id, expense.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> deleteExpense(int id) async {
    await _db.deleteById('expenses', id);
    await reloadAll();
  }

  Future<void> saveBudget(Budget budget) async {
    await _db.insert('budgets', budget.toDbMap(includeId: false));
    await reloadAll();
  }

  Future<void> deleteBudget(int id) async {
    await _db.deleteById('budgets', id);
    await reloadAll();
  }

  // ---- Calendar Events ----
  Future<void> saveEvent(CalendarEvent event) async {
    if (event.id == 0) {
      await _db.insert('calendar_events', event.toDbMap(includeId: false));
    } else {
      await _db.updateById('calendar_events', event.id, event.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> deleteEvent(int id) async {
    await _db.deleteById('calendar_events', id);
    await reloadAll();
  }

  // ---- Goals & Milestones ----
  Future<void> saveGoal(Goal goal) async {
    if (goal.id == 0) {
      await _db.insert('goals', goal.toDbMap(includeId: false));
    } else {
      await _db.updateById('goals', goal.id, goal.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> deleteGoal(int id) async {
    await _db.deleteById('goals', id);
    await reloadAll();
  }

  Future<void> addMilestone(int goalId, String title) async {
    final existingCount = milestones.where((m) => m.goalId == goalId).length;
    await _db.insert(
      'milestones',
      Milestone(goalId: goalId, title: title.trim(), sortOrder: existingCount)
          .toDbMap(includeId: false),
    );
    await _recalculateGoalProgress(goalId);
    await reloadAll();
  }

  Future<void> toggleMilestone(Milestone milestone) async {
    final next = !milestone.isCompleted;
    await _db.updateById(
      'milestones',
      milestone.id,
      milestone
          .copyWith(
            isCompleted: next,
            completedAtMillis: next ? DateTime.now().millisecondsSinceEpoch : null,
            clearCompletedAt: !next,
          )
          .toDbMap(includeId: false),
    );
    await _recalculateGoalProgress(milestone.goalId);
    await reloadAll();
  }

  Future<void> deleteMilestone(Milestone milestone) async {
    await _db.deleteById('milestones', milestone.id);
    await _recalculateGoalProgress(milestone.goalId);
    await reloadAll();
  }

  Future<void> _recalculateGoalProgress(int goalId) async {
    final goal = goals.where((g) => g.id == goalId).firstOrNull;
    if (goal == null || goal.isManualProgress) return;
    final ms = await _db.getMilestones();
    final forGoal = ms.where((m) => m.goalId == goalId).toList();
    final pct = forGoal.isEmpty
        ? 0
        : ((forGoal.where((m) => m.isCompleted).length / forGoal.length) * 100).round();
    final status = pct == 100 ? 'COMPLETED' : (goal.status == 'COMPLETED' ? 'ACTIVE' : goal.status);
    await _db.updateById(
      'goals',
      goal.id,
      goal
          .copyWith(
            progressPercent: pct,
            status: status,
            completedAtMillis: pct == 100 ? DateTime.now().millisecondsSinceEpoch : null,
            clearCompletedAt: pct < 100,
          )
          .toDbMap(includeId: false),
    );
  }

  // ---- Habits ----
  Future<void> saveHabit(Habit habit) async {
    if (habit.id == 0) {
      await _db.insert('habits', habit.toDbMap(includeId: false));
    } else {
      await _db.updateById('habits', habit.id, habit.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> toggleHabit(int habitId, int epochDay) async {
    await _db.toggleHabitCompletion(habitId, epochDay);
    await reloadAll();
  }

  Future<void> deleteHabit(int id) async {
    await _db.deleteById('habits', id);
    await reloadAll();
  }

  // ---- Ideas & Notes ----
  Future<void> saveIdea(Idea idea) async {
    if (idea.id == 0) {
      await _db.insert('ideas', idea.toDbMap(includeId: false));
    } else {
      await _db.updateById('ideas', idea.id, idea.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> toggleIdeaFavorite(Idea idea) async {
    await _db.updateById(
      'ideas',
      idea.id,
      idea
          .copyWith(
            isFavorite: !idea.isFavorite,
            updatedAtMillis: DateTime.now().millisecondsSinceEpoch,
          )
          .toDbMap(includeId: false),
    );
    await reloadAll();
  }

  Future<void> deleteIdea(int id) async {
    await _db.deleteById('ideas', id);
    await reloadAll();
  }

  Future<void> promoteIdeaToTask(Idea idea) async {
    await saveTask(TaskItem(
      title: idea.title,
      description: idea.description,
      scheduledDateEpochDay: todayEpochDay(),
      goalId: idea.goalId,
      createdAtMillis: DateTime.now().millisecondsSinceEpoch,
    ));
  }

  Future<void> saveNote(NoteItem note) async {
    if (note.id == 0) {
      await _db.insert('notes', note.toDbMap(includeId: false));
    } else {
      await _db.updateById('notes', note.id, note.toDbMap(includeId: false));
    }
    await reloadAll();
  }

  Future<void> toggleNotePin(NoteItem note) async {
    await _db.updateById(
      'notes',
      note.id,
      note
          .copyWith(
            isPinned: !note.isPinned,
            updatedAtMillis: DateTime.now().millisecondsSinceEpoch,
          )
          .toDbMap(includeId: false),
    );
    await reloadAll();
  }

  Future<void> deleteNote(int id) async {
    await _db.deleteById('notes', id);
    await reloadAll();
  }

  // ---- Backup & CSV ----
  String exportBackupJson() {
    final backup = DayglassBackup(
      exportedAtMillis: DateTime.now().millisecondsSinceEpoch,
      appVersion: '1.6.1',
      goals: goals,
      milestones: milestones,
      tasks: tasks,
      calendarEvents: events,
      habits: habits,
      habitCompletions: habitCompletions,
      ideas: ideas,
      notes: notes,
      reminders: reminders,
      expenses: expenses,
      accounts: accounts,
      budgets: budgets,
      financeCategories: financeCategories,
    );
    return BackupManager.encodeBackup(backup);
  }

  Future<void> restoreBackupJson(String rawJson) async {
    final backup = BackupManager.parseAndValidate(rawJson);
    await _db.replaceFromBackup(backup);
    await reloadAll();
  }

  String exportExpensesCsv() => ExpenseCsvManager.exportToCsv(expenses);

  Future<int> importExpensesCsv(String rawCsv) async {
    final imported = ExpenseCsvManager.parseAndValidateCsv(rawCsv);
    for (final e in imported) {
      await _db.insert('expenses', e.toDbMap(includeId: false));
    }
    await reloadAll();
    return imported.length;
  }

  Future<void> clearAllData() async {
    await _db.clearAllData();
    await reloadAll();
  }
}

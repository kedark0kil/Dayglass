import 'dart:convert';
import '../models/entities.dart';

class DayglassBackup {
  static const int currentSchemaVersion = 1;

  final int schemaVersion;
  final String appVersion;
  final int exportedAtMillis;
  final List<Goal> goals;
  final List<Milestone> milestones;
  final List<TaskItem> tasks;
  final List<CalendarEvent> calendarEvents;
  final List<Habit> habits;
  final List<HabitCompletion> habitCompletions;
  final List<Idea> ideas;
  final List<NoteItem> notes;
  final List<Reminder> reminders;
  final List<Expense> expenses;
  final List<Account> accounts;
  final List<Budget> budgets;
  final List<FinanceCategory> financeCategories;

  const DayglassBackup({
    this.schemaVersion = currentSchemaVersion,
    this.appVersion = '1.6.1',
    required this.exportedAtMillis,
    this.goals = const [],
    this.milestones = const [],
    this.tasks = const [],
    this.calendarEvents = const [],
    this.habits = const [],
    this.habitCompletions = const [],
    this.ideas = const [],
    this.notes = const [],
    this.reminders = const [],
    this.expenses = const [],
    this.accounts = const [],
    this.budgets = const [],
    this.financeCategories = const [],
  });

  Map<String, dynamic> toJson() => {
        'schemaVersion': schemaVersion,
        'appVersion': appVersion,
        'exportedAtMillis': exportedAtMillis,
        'goals': goals.map((e) => e.toJson()).toList(),
        'milestones': milestones.map((e) => e.toJson()).toList(),
        'tasks': tasks.map((e) => e.toJson()).toList(),
        'calendarEvents': calendarEvents.map((e) => e.toJson()).toList(),
        'habits': habits.map((e) => e.toJson()).toList(),
        'habitCompletions': habitCompletions.map((e) => e.toJson()).toList(),
        'ideas': ideas.map((e) => e.toJson()).toList(),
        'notes': notes.map((e) => e.toJson()).toList(),
        'reminders': reminders.map((e) => e.toJson()).toList(),
        'expenses': expenses.map((e) => e.toJson()).toList(),
        'accounts': accounts.map((e) => e.toJson()).toList(),
        'budgets': budgets.map((e) => e.toJson()).toList(),
        'financeCategories': financeCategories.map((e) => e.toJson()).toList(),
      };

  static List<T> _decodeList<T>(
    Map<String, dynamic> json,
    String key,
    T Function(Map<String, dynamic>) fromMap,
  ) {
    final raw = json[key];
    if (raw == null) return [];
    if (raw is! List) {
      throw FormatException('Invalid "$key" array in backup.');
    }
    return raw.map((item) {
      if (item is! Map) {
        throw FormatException('Invalid item in "$key".');
      }
      return fromMap(Map<String, dynamic>.from(item));
    }).toList();
  }

  factory DayglassBackup.fromJson(Map<String, dynamic> json) => DayglassBackup(
        schemaVersion: (json['schemaVersion'] as num?)?.toInt() ?? 1,
        appVersion: (json['appVersion'] as String?) ?? '1.6.1',
        exportedAtMillis: (json['exportedAtMillis'] as num?)?.toInt() ??
            DateTime.now().millisecondsSinceEpoch,
        goals: _decodeList(json, 'goals', Goal.fromMap),
        milestones: _decodeList(json, 'milestones', Milestone.fromMap),
        tasks: _decodeList(json, 'tasks', TaskItem.fromMap),
        calendarEvents: _decodeList(json, 'calendarEvents', CalendarEvent.fromMap),
        habits: _decodeList(json, 'habits', Habit.fromMap),
        habitCompletions:
            _decodeList(json, 'habitCompletions', HabitCompletion.fromMap),
        ideas: _decodeList(json, 'ideas', Idea.fromMap),
        notes: _decodeList(json, 'notes', NoteItem.fromMap),
        reminders: _decodeList(json, 'reminders', Reminder.fromMap),
        expenses: _decodeList(json, 'expenses', Expense.fromMap),
        accounts: _decodeList(json, 'accounts', Account.fromMap),
        budgets: _decodeList(json, 'budgets', Budget.fromMap),
        financeCategories:
            _decodeList(json, 'financeCategories', FinanceCategory.fromMap),
      );
}

class BackupManager {
  static String encodeBackup(DayglassBackup backup) {
    const encoder = JsonEncoder.withIndent('  ');
    return encoder.convert(backup.toJson());
  }

  static DayglassBackup parseAndValidate(String rawJson) {
    final trimmed = rawJson.trim();
    if (trimmed.isEmpty) {
      throw const FormatException('Backup file is empty.');
    }

    final decoded = jsonDecode(trimmed);
    if (decoded is! Map) {
      throw const FormatException('Backup root must be a JSON object.');
    }

    final backup = DayglassBackup.fromJson(Map<String, dynamic>.from(decoded));
    validateBackup(backup);
    return backup;
  }

  /// Strict validation matching Dayglass Android security audit fixes.
  static void validateBackup(DayglassBackup backup) {
    if (backup.schemaVersion < 1 ||
        backup.schemaVersion > DayglassBackup.currentSchemaVersion) {
      throw FormatException(
        'Unsupported backup schema version: ${backup.schemaVersion}.',
      );
    }

    void checkUniqueIds(String label, Iterable<int> ids) {
      final seen = <int>{};
      for (final id in ids) {
        if (!seen.add(id)) {
          throw FormatException('Backup contains duplicate $label id: $id.');
        }
      }
    }

    checkUniqueIds('goal', backup.goals.map((e) => e.id));
    checkUniqueIds('milestone', backup.milestones.map((e) => e.id));
    checkUniqueIds('task', backup.tasks.map((e) => e.id));
    checkUniqueIds('calendarEvent', backup.calendarEvents.map((e) => e.id));
    checkUniqueIds('habit', backup.habits.map((e) => e.id));
    checkUniqueIds('idea', backup.ideas.map((e) => e.id));
    checkUniqueIds('note', backup.notes.map((e) => e.id));
    checkUniqueIds('reminder', backup.reminders.map((e) => e.id));
    checkUniqueIds('expense', backup.expenses.map((e) => e.id));
    checkUniqueIds('account', backup.accounts.map((e) => e.id));
    checkUniqueIds('budget', backup.budgets.map((e) => e.id));
    checkUniqueIds('financeCategory', backup.financeCategories.map((e) => e.id));

    for (final e in backup.expenses) {
      if (!e.amount.isFinite || e.amount <= 0) {
        throw FormatException(
          'Expense "${e.title}" has invalid amount: ${e.amount}.',
        );
      }
      if (e.timeMinutes != null && (e.timeMinutes! < 0 || e.timeMinutes! > 1439)) {
        throw FormatException(
          'Expense "${e.title}" has invalid timeMinutes: ${e.timeMinutes}.',
        );
      }
    }

    for (final b in backup.budgets) {
      if (!b.monthlyLimit.isFinite || b.monthlyLimit <= 0) {
        throw FormatException(
          'Budget "${b.categoryName}" has invalid monthlyLimit: ${b.monthlyLimit}.',
        );
      }
    }

    for (final a in backup.accounts) {
      if (!a.initialBalance.isFinite) {
        throw FormatException(
          'Account "${a.name}" has invalid initialBalance: ${a.initialBalance}.',
        );
      }
    }
  }
}

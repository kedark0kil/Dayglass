import 'package:path/path.dart' as p;
import 'package:sqflite/sqflite.dart';
import '../models/entities.dart';
import 'backup_manager.dart';

class DayglassDatabase {
  static const _dbName = 'dayglass.db';
  static const _dbVersion = 1;

  Database? _db;

  Future<Database> get database async {
    final existing = _db;
    if (existing != null && existing.isOpen) return existing;
    final dir = await getDatabasesPath();
    final path = p.join(dir, _dbName);
    _db = await openDatabase(
      path,
      version: _dbVersion,
      onConfigure: (db) async => db.execute('PRAGMA foreign_keys = ON'),
      onCreate: _onCreate,
    );
    return _db!;
  }

  Future<void> _onCreate(Database db, int version) async {
    await db.execute('''
      CREATE TABLE goals (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT NOT NULL DEFAULT '',
        category TEXT NOT NULL DEFAULT 'PERSONAL',
        status TEXT NOT NULL DEFAULT 'ACTIVE',
        priority TEXT NOT NULL DEFAULT 'MEDIUM',
        startDateEpochDay INTEGER NOT NULL,
        targetDateEpochDay INTEGER,
        progressPercent INTEGER NOT NULL DEFAULT 0,
        isManualProgress INTEGER NOT NULL DEFAULT 0,
        notes TEXT NOT NULL DEFAULT '',
        createdAtMillis INTEGER NOT NULL,
        completedAtMillis INTEGER
      )
    ''');

    await db.execute('''
      CREATE TABLE milestones (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        goalId INTEGER NOT NULL,
        title TEXT NOT NULL,
        isCompleted INTEGER NOT NULL DEFAULT 0,
        sortOrder INTEGER NOT NULL DEFAULT 0,
        completedAtMillis INTEGER,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE CASCADE
      )
    ''');
    await db.execute('CREATE INDEX idx_milestones_goalId ON milestones(goalId)');

    await db.execute('''
      CREATE TABLE tasks (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT NOT NULL DEFAULT '',
        scheduledDateEpochDay INTEGER NOT NULL,
        scheduledTimeMinutes INTEGER,
        priority TEXT NOT NULL DEFAULT 'MEDIUM',
        goalId INTEGER,
        isCompleted INTEGER NOT NULL DEFAULT 0,
        sortOrder INTEGER NOT NULL DEFAULT 0,
        createdAtMillis INTEGER NOT NULL,
        completedAtMillis INTEGER,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE SET NULL
      )
    ''');
    await db.execute('CREATE INDEX idx_tasks_date ON tasks(scheduledDateEpochDay)');

    await db.execute('''
      CREATE TABLE calendar_events (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT NOT NULL DEFAULT '',
        dateEpochDay INTEGER NOT NULL,
        startTimeMinutes INTEGER,
        endTimeMinutes INTEGER,
        category TEXT NOT NULL DEFAULT 'PERSONAL',
        priority TEXT NOT NULL DEFAULT 'MEDIUM',
        location TEXT NOT NULL DEFAULT '',
        goalId INTEGER,
        createdAtMillis INTEGER NOT NULL,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE SET NULL
      )
    ''');
    await db.execute('CREATE INDEX idx_events_date ON calendar_events(dateEpochDay)');

    await db.execute('''
      CREATE TABLE expenses (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        amount REAL NOT NULL,
        transactionType TEXT NOT NULL DEFAULT 'EXPENSE',
        category TEXT NOT NULL DEFAULT 'Other',
        dateEpochDay INTEGER NOT NULL,
        timeMinutes INTEGER,
        paymentMethod TEXT NOT NULL DEFAULT 'CARD',
        accountName TEXT NOT NULL DEFAULT 'Cash',
        toAccountName TEXT NOT NULL DEFAULT '',
        notes TEXT NOT NULL DEFAULT '',
        goalId INTEGER,
        createdAtMillis INTEGER NOT NULL,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE SET NULL
      )
    ''');
    await db.execute('CREATE INDEX idx_expenses_date ON expenses(dateEpochDay)');

    await db.execute('''
      CREATE TABLE accounts (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name TEXT NOT NULL UNIQUE,
        accountType TEXT NOT NULL DEFAULT 'BANK',
        initialBalance REAL NOT NULL DEFAULT 0.0,
        createdAtMillis INTEGER NOT NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE budgets (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        categoryName TEXT NOT NULL,
        monthlyLimit REAL NOT NULL,
        yearMonth TEXT NOT NULL,
        createdAtMillis INTEGER NOT NULL,
        UNIQUE(categoryName, yearMonth)
      )
    ''');

    await db.execute('''
      CREATE TABLE finance_categories (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name TEXT NOT NULL,
        transactionType TEXT NOT NULL DEFAULT 'EXPENSE',
        colorHex INTEGER NOT NULL DEFAULT 4287331583,
        createdAtMillis INTEGER NOT NULL,
        UNIQUE(name, transactionType)
      )
    ''');

    await db.execute('''
      CREATE TABLE habits (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT NOT NULL DEFAULT '',
        category TEXT NOT NULL DEFAULT 'PERSONAL',
        targetDaysPerWeek INTEGER NOT NULL DEFAULT 7,
        reminderTimeMinutes INTEGER,
        isArchived INTEGER NOT NULL DEFAULT 0,
        createdAtMillis INTEGER NOT NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE habit_completions (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        habitId INTEGER NOT NULL,
        dateEpochDay INTEGER NOT NULL,
        completedAtMillis INTEGER NOT NULL,
        UNIQUE(habitId, dateEpochDay),
        FOREIGN KEY (habitId) REFERENCES habits (id) ON DELETE CASCADE
      )
    ''');

    await db.execute('''
      CREATE TABLE ideas (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT NOT NULL DEFAULT '',
        category TEXT NOT NULL DEFAULT 'MISCELLANEOUS',
        tags TEXT NOT NULL DEFAULT '',
        goalId INTEGER,
        isFavorite INTEGER NOT NULL DEFAULT 0,
        createdAtMillis INTEGER NOT NULL,
        updatedAtMillis INTEGER NOT NULL,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE SET NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE notes (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        content TEXT NOT NULL DEFAULT '',
        goalId INTEGER,
        isPinned INTEGER NOT NULL DEFAULT 0,
        createdAtMillis INTEGER NOT NULL,
        updatedAtMillis INTEGER NOT NULL,
        FOREIGN KEY (goalId) REFERENCES goals (id) ON DELETE SET NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE reminders (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        targetType TEXT NOT NULL,
        targetId INTEGER NOT NULL,
        title TEXT NOT NULL,
        message TEXT NOT NULL DEFAULT '',
        triggerAtMillis INTEGER NOT NULL,
        isDailyRecurring INTEGER NOT NULL DEFAULT 0,
        isEnabled INTEGER NOT NULL DEFAULT 1
      )
    ''');
  }

  Future<List<T>> _queryAll<T>(
    String table,
    T Function(Map<String, dynamic>) fromMap, {
    String? orderBy,
  }) async {
    final db = await database;
    final rows = await db.query(table, orderBy: orderBy);
    return rows.map(fromMap).toList();
  }

  Future<List<Goal>> getGoals() => _queryAll('goals', Goal.fromMap, orderBy: 'createdAtMillis DESC');
  Future<List<Milestone>> getMilestones() => _queryAll('milestones', Milestone.fromMap, orderBy: 'sortOrder ASC, id ASC');
  Future<List<TaskItem>> getTasks() => _queryAll('tasks', TaskItem.fromMap, orderBy: 'scheduledDateEpochDay ASC, scheduledTimeMinutes ASC, id ASC');
  Future<List<CalendarEvent>> getEvents() => _queryAll('calendar_events', CalendarEvent.fromMap, orderBy: 'dateEpochDay ASC, startTimeMinutes ASC');
  Future<List<Expense>> getExpenses() => _queryAll('expenses', Expense.fromMap, orderBy: 'dateEpochDay DESC, timeMinutes DESC, id DESC');
  Future<List<Account>> getAccounts() => _queryAll('accounts', Account.fromMap, orderBy: 'name ASC');
  Future<List<Budget>> getBudgets() => _queryAll('budgets', Budget.fromMap, orderBy: 'yearMonth DESC, categoryName ASC');
  Future<List<FinanceCategory>> getFinanceCategories() => _queryAll('finance_categories', FinanceCategory.fromMap, orderBy: 'name ASC');
  Future<List<Habit>> getHabits() => _queryAll('habits', Habit.fromMap, orderBy: 'createdAtMillis ASC');
  Future<List<HabitCompletion>> getHabitCompletions() => _queryAll('habit_completions', HabitCompletion.fromMap);
  Future<List<Idea>> getIdeas() => _queryAll('ideas', Idea.fromMap, orderBy: 'isFavorite DESC, updatedAtMillis DESC');
  Future<List<NoteItem>> getNotes() => _queryAll('notes', NoteItem.fromMap, orderBy: 'isPinned DESC, updatedAtMillis DESC');
  Future<List<Reminder>> getReminders() => _queryAll('reminders', Reminder.fromMap, orderBy: 'triggerAtMillis ASC');

  Future<int> insert(String table, Map<String, dynamic> map) async {
    final db = await database;
    return db.insert(table, map, conflictAlgorithm: ConflictAlgorithm.replace);
  }

  Future<int> updateById(String table, int id, Map<String, dynamic> map) async {
    final db = await database;
    return db.update(table, map, where: 'id = ?', whereArgs: [id]);
  }

  Future<int> deleteById(String table, int id) async {
    final db = await database;
    return db.delete(table, where: 'id = ?', whereArgs: [id]);
  }

  Future<void> toggleHabitCompletion(int habitId, int epochDay) async {
    final db = await database;
    final existing = await db.query(
      'habit_completions',
      where: 'habitId = ? AND dateEpochDay = ?',
      whereArgs: [habitId, epochDay],
    );
    if (existing.isNotEmpty) {
      await db.delete(
        'habit_completions',
        where: 'habitId = ? AND dateEpochDay = ?',
        whereArgs: [habitId, epochDay],
      );
    } else {
      await db.insert('habit_completions', {
        'habitId': habitId,
        'dateEpochDay': epochDay,
        'completedAtMillis': DateTime.now().millisecondsSinceEpoch,
      });
    }
  }

  Future<void> clearAllData() async {
    final db = await database;
    await db.transaction((txn) async {
      for (final table in const [
        'habit_completions',
        'milestones',
        'tasks',
        'calendar_events',
        'expenses',
        'ideas',
        'notes',
        'reminders',
        'budgets',
        'accounts',
        'finance_categories',
        'habits',
        'goals',
      ]) {
        await txn.delete(table);
      }
    });
  }

  Future<void> replaceFromBackup(DayglassBackup backup) async {
    final db = await database;
    await db.transaction((txn) async {
      for (final table in const [
        'habit_completions',
        'milestones',
        'tasks',
        'calendar_events',
        'expenses',
        'ideas',
        'notes',
        'reminders',
        'budgets',
        'accounts',
        'finance_categories',
        'habits',
        'goals',
      ]) {
        await txn.delete(table);
      }

      for (final g in backup.goals) {
        await txn.insert('goals', g.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final m in backup.milestones) {
        await txn.insert('milestones', m.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final t in backup.tasks) {
        await txn.insert('tasks', t.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final e in backup.calendarEvents) {
        await txn.insert('calendar_events', e.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final h in backup.habits) {
        await txn.insert('habits', h.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final hc in backup.habitCompletions) {
        await txn.insert('habit_completions', hc.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final i in backup.ideas) {
        await txn.insert('ideas', i.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final n in backup.notes) {
        await txn.insert('notes', n.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final r in backup.reminders) {
        await txn.insert('reminders', r.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final ex in backup.expenses) {
        await txn.insert('expenses', ex.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final a in backup.accounts) {
        await txn.insert('accounts', a.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final b in backup.budgets) {
        await txn.insert('budgets', b.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
      for (final fc in backup.financeCategories) {
        await txn.insert('finance_categories', fc.toDbMap(), conflictAlgorithm: ConflictAlgorithm.replace);
      }
    });
  }
}

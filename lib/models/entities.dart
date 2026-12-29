class Goal {
  final int id;
  final String title;
  final String description;
  final String category;
  final String status;
  final String priority;
  final int startDateEpochDay;
  final int? targetDateEpochDay;
  final int progressPercent;
  final bool isManualProgress;
  final String notes;
  final int createdAtMillis;
  final int? completedAtMillis;

  const Goal({
    this.id = 0,
    required this.title,
    this.description = '',
    this.category = 'PERSONAL',
    this.status = 'ACTIVE',
    this.priority = 'MEDIUM',
    required this.startDateEpochDay,
    this.targetDateEpochDay,
    this.progressPercent = 0,
    this.isManualProgress = false,
    this.notes = '',
    required this.createdAtMillis,
    this.completedAtMillis,
  });

  Goal copyWith({
    int? id,
    String? title,
    String? description,
    String? category,
    String? status,
    String? priority,
    int? startDateEpochDay,
    int? targetDateEpochDay,
    bool clearTargetDate = false,
    int? progressPercent,
    bool? isManualProgress,
    String? notes,
    int? createdAtMillis,
    int? completedAtMillis,
    bool clearCompletedAt = false,
  }) =>
      Goal(
        id: id ?? this.id,
        title: title ?? this.title,
        description: description ?? this.description,
        category: category ?? this.category,
        status: status ?? this.status,
        priority: priority ?? this.priority,
        startDateEpochDay: startDateEpochDay ?? this.startDateEpochDay,
        targetDateEpochDay: clearTargetDate ? null : (targetDateEpochDay ?? this.targetDateEpochDay),
        progressPercent: progressPercent ?? this.progressPercent,
        isManualProgress: isManualProgress ?? this.isManualProgress,
        notes: notes ?? this.notes,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
        completedAtMillis: clearCompletedAt ? null : (completedAtMillis ?? this.completedAtMillis),
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'description': description,
        'category': category,
        'status': status,
        'priority': priority,
        'startDateEpochDay': startDateEpochDay,
        'targetDateEpochDay': targetDateEpochDay,
        'progressPercent': progressPercent,
        'isManualProgress': isManualProgress ? 1 : 0,
        'notes': notes,
        'createdAtMillis': createdAtMillis,
        'completedAtMillis': completedAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'description': description,
        'category': category,
        'status': status,
        'priority': priority,
        'startDateEpochDay': startDateEpochDay,
        'targetDateEpochDay': targetDateEpochDay,
        'progressPercent': progressPercent,
        'isManualProgress': isManualProgress,
        'notes': notes,
        'createdAtMillis': createdAtMillis,
        'completedAtMillis': completedAtMillis,
      };

  factory Goal.fromMap(Map<String, dynamic> m) => Goal(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        description: (m['description'] as String?) ?? '',
        category: (m['category'] as String?) ?? 'PERSONAL',
        status: (m['status'] as String?) ?? 'ACTIVE',
        priority: (m['priority'] as String?) ?? 'MEDIUM',
        startDateEpochDay: (m['startDateEpochDay'] as num?)?.toInt() ?? 0,
        targetDateEpochDay: (m['targetDateEpochDay'] as num?)?.toInt(),
        progressPercent: (m['progressPercent'] as num?)?.toInt() ?? 0,
        isManualProgress: m['isManualProgress'] == true || m['isManualProgress'] == 1,
        notes: (m['notes'] as String?) ?? '',
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
        completedAtMillis: (m['completedAtMillis'] as num?)?.toInt(),
      );
}

class Milestone {
  final int id;
  final int goalId;
  final String title;
  final bool isCompleted;
  final int sortOrder;
  final int? completedAtMillis;

  const Milestone({
    this.id = 0,
    required this.goalId,
    required this.title,
    this.isCompleted = false,
    this.sortOrder = 0,
    this.completedAtMillis,
  });

  Milestone copyWith({
    int? id,
    int? goalId,
    String? title,
    bool? isCompleted,
    int? sortOrder,
    int? completedAtMillis,
    bool clearCompletedAt = false,
  }) =>
      Milestone(
        id: id ?? this.id,
        goalId: goalId ?? this.goalId,
        title: title ?? this.title,
        isCompleted: isCompleted ?? this.isCompleted,
        sortOrder: sortOrder ?? this.sortOrder,
        completedAtMillis: clearCompletedAt ? null : (completedAtMillis ?? this.completedAtMillis),
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'goalId': goalId,
        'title': title,
        'isCompleted': isCompleted ? 1 : 0,
        'sortOrder': sortOrder,
        'completedAtMillis': completedAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'goalId': goalId,
        'title': title,
        'isCompleted': isCompleted,
        'sortOrder': sortOrder,
        'completedAtMillis': completedAtMillis,
      };

  factory Milestone.fromMap(Map<String, dynamic> m) => Milestone(
        id: (m['id'] as num?)?.toInt() ?? 0,
        goalId: (m['goalId'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        isCompleted: m['isCompleted'] == true || m['isCompleted'] == 1,
        sortOrder: (m['sortOrder'] as num?)?.toInt() ?? 0,
        completedAtMillis: (m['completedAtMillis'] as num?)?.toInt(),
      );
}

class TaskItem {
  final int id;
  final String title;
  final String description;
  final int scheduledDateEpochDay;
  final int? scheduledTimeMinutes;
  final String priority;
  final int? goalId;
  final bool isCompleted;
  final int sortOrder;
  final int createdAtMillis;
  final int? completedAtMillis;

  const TaskItem({
    this.id = 0,
    required this.title,
    this.description = '',
    required this.scheduledDateEpochDay,
    this.scheduledTimeMinutes,
    this.priority = 'MEDIUM',
    this.goalId,
    this.isCompleted = false,
    this.sortOrder = 0,
    required this.createdAtMillis,
    this.completedAtMillis,
  });

  TaskItem copyWith({
    int? id,
    String? title,
    String? description,
    int? scheduledDateEpochDay,
    int? scheduledTimeMinutes,
    bool clearTime = false,
    String? priority,
    int? goalId,
    bool clearGoal = false,
    bool? isCompleted,
    int? sortOrder,
    int? createdAtMillis,
    int? completedAtMillis,
    bool clearCompletedAt = false,
  }) =>
      TaskItem(
        id: id ?? this.id,
        title: title ?? this.title,
        description: description ?? this.description,
        scheduledDateEpochDay: scheduledDateEpochDay ?? this.scheduledDateEpochDay,
        scheduledTimeMinutes: clearTime ? null : (scheduledTimeMinutes ?? this.scheduledTimeMinutes),
        priority: priority ?? this.priority,
        goalId: clearGoal ? null : (goalId ?? this.goalId),
        isCompleted: isCompleted ?? this.isCompleted,
        sortOrder: sortOrder ?? this.sortOrder,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
        completedAtMillis: clearCompletedAt ? null : (completedAtMillis ?? this.completedAtMillis),
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'description': description,
        'scheduledDateEpochDay': scheduledDateEpochDay,
        'scheduledTimeMinutes': scheduledTimeMinutes,
        'priority': priority,
        'goalId': goalId,
        'isCompleted': isCompleted ? 1 : 0,
        'sortOrder': sortOrder,
        'createdAtMillis': createdAtMillis,
        'completedAtMillis': completedAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'description': description,
        'scheduledDateEpochDay': scheduledDateEpochDay,
        'scheduledTimeMinutes': scheduledTimeMinutes,
        'priority': priority,
        'goalId': goalId,
        'isCompleted': isCompleted,
        'sortOrder': sortOrder,
        'createdAtMillis': createdAtMillis,
        'completedAtMillis': completedAtMillis,
      };

  factory TaskItem.fromMap(Map<String, dynamic> m) => TaskItem(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        description: (m['description'] as String?) ?? '',
        scheduledDateEpochDay: (m['scheduledDateEpochDay'] as num?)?.toInt() ?? 0,
        scheduledTimeMinutes: (m['scheduledTimeMinutes'] as num?)?.toInt(),
        priority: (m['priority'] as String?) ?? 'MEDIUM',
        goalId: (m['goalId'] as num?)?.toInt(),
        isCompleted: m['isCompleted'] == true || m['isCompleted'] == 1,
        sortOrder: (m['sortOrder'] as num?)?.toInt() ?? 0,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
        completedAtMillis: (m['completedAtMillis'] as num?)?.toInt(),
      );
}

class CalendarEvent {
  final int id;
  final String title;
  final String description;
  final int dateEpochDay;
  final int? startTimeMinutes;
  final int? endTimeMinutes;
  final String category;
  final String priority;
  final String location;
  final int? goalId;
  final int createdAtMillis;

  const CalendarEvent({
    this.id = 0,
    required this.title,
    this.description = '',
    required this.dateEpochDay,
    this.startTimeMinutes,
    this.endTimeMinutes,
    this.category = 'PERSONAL',
    this.priority = 'MEDIUM',
    this.location = '',
    this.goalId,
    required this.createdAtMillis,
  });

  CalendarEvent copyWith({
    int? id,
    String? title,
    String? description,
    int? dateEpochDay,
    int? startTimeMinutes,
    bool clearStartTime = false,
    int? endTimeMinutes,
    bool clearEndTime = false,
    String? category,
    String? priority,
    String? location,
    int? goalId,
    int? createdAtMillis,
  }) =>
      CalendarEvent(
        id: id ?? this.id,
        title: title ?? this.title,
        description: description ?? this.description,
        dateEpochDay: dateEpochDay ?? this.dateEpochDay,
        startTimeMinutes: clearStartTime ? null : (startTimeMinutes ?? this.startTimeMinutes),
        endTimeMinutes: clearEndTime ? null : (endTimeMinutes ?? this.endTimeMinutes),
        category: category ?? this.category,
        priority: priority ?? this.priority,
        location: location ?? this.location,
        goalId: goalId ?? this.goalId,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'description': description,
        'dateEpochDay': dateEpochDay,
        'startTimeMinutes': startTimeMinutes,
        'endTimeMinutes': endTimeMinutes,
        'category': category,
        'priority': priority,
        'location': location,
        'goalId': goalId,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory CalendarEvent.fromMap(Map<String, dynamic> m) => CalendarEvent(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        description: (m['description'] as String?) ?? '',
        dateEpochDay: (m['dateEpochDay'] as num?)?.toInt() ?? 0,
        startTimeMinutes: (m['startTimeMinutes'] as num?)?.toInt(),
        endTimeMinutes: (m['endTimeMinutes'] as num?)?.toInt(),
        category: (m['category'] as String?) ?? 'PERSONAL',
        priority: (m['priority'] as String?) ?? 'MEDIUM',
        location: (m['location'] as String?) ?? '',
        goalId: (m['goalId'] as num?)?.toInt(),
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Expense {
  final int id;
  final String title;
  final double amount;
  final String transactionType;
  final String category;
  final int dateEpochDay;
  final int? timeMinutes;
  final String paymentMethod;
  final String accountName;
  final String toAccountName;
  final String notes;
  final int? goalId;
  final int createdAtMillis;

  const Expense({
    this.id = 0,
    required this.title,
    required this.amount,
    this.transactionType = 'EXPENSE',
    this.category = 'Other',
    required this.dateEpochDay,
    this.timeMinutes,
    this.paymentMethod = 'CARD',
    this.accountName = 'Cash',
    this.toAccountName = '',
    this.notes = '',
    this.goalId,
    required this.createdAtMillis,
  });

  Expense copyWith({
    int? id,
    String? title,
    double? amount,
    String? transactionType,
    String? category,
    int? dateEpochDay,
    int? timeMinutes,
    bool clearTime = false,
    String? paymentMethod,
    String? accountName,
    String? toAccountName,
    String? notes,
    int? goalId,
    int? createdAtMillis,
  }) =>
      Expense(
        id: id ?? this.id,
        title: title ?? this.title,
        amount: amount ?? this.amount,
        transactionType: transactionType ?? this.transactionType,
        category: category ?? this.category,
        dateEpochDay: dateEpochDay ?? this.dateEpochDay,
        timeMinutes: clearTime ? null : (timeMinutes ?? this.timeMinutes),
        paymentMethod: paymentMethod ?? this.paymentMethod,
        accountName: accountName ?? this.accountName,
        toAccountName: toAccountName ?? this.toAccountName,
        notes: notes ?? this.notes,
        goalId: goalId ?? this.goalId,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'amount': amount,
        'transactionType': transactionType,
        'category': category,
        'dateEpochDay': dateEpochDay,
        'timeMinutes': timeMinutes,
        'paymentMethod': paymentMethod,
        'accountName': accountName,
        'toAccountName': toAccountName,
        'notes': notes,
        'goalId': goalId,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory Expense.fromMap(Map<String, dynamic> m) => Expense(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        amount: (m['amount'] as num?)?.toDouble() ?? 0.0,
        transactionType: (m['transactionType'] as String?) ?? 'EXPENSE',
        category: (m['category'] as String?) ?? 'Other',
        dateEpochDay: (m['dateEpochDay'] as num?)?.toInt() ?? 0,
        timeMinutes: (m['timeMinutes'] as num?)?.toInt(),
        paymentMethod: (m['paymentMethod'] as String?) ?? 'CARD',
        accountName: (m['accountName'] as String?) ?? 'Cash',
        toAccountName: (m['toAccountName'] as String?) ?? '',
        notes: (m['notes'] as String?) ?? '',
        goalId: (m['goalId'] as num?)?.toInt(),
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Account {
  final int id;
  final String name;
  final String accountType;
  final double initialBalance;
  final int createdAtMillis;

  const Account({
    this.id = 0,
    required this.name,
    this.accountType = 'BANK',
    this.initialBalance = 0.0,
    required this.createdAtMillis,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'name': name,
        'accountType': accountType,
        'initialBalance': initialBalance,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory Account.fromMap(Map<String, dynamic> m) => Account(
        id: (m['id'] as num?)?.toInt() ?? 0,
        name: (m['name'] as String?) ?? '',
        accountType: (m['accountType'] as String?) ?? 'BANK',
        initialBalance: (m['initialBalance'] as num?)?.toDouble() ?? 0.0,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Budget {
  final int id;
  final String categoryName;
  final double monthlyLimit;
  final String yearMonth;
  final int createdAtMillis;

  const Budget({
    this.id = 0,
    required this.categoryName,
    required this.monthlyLimit,
    required this.yearMonth,
    required this.createdAtMillis,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'categoryName': categoryName,
        'monthlyLimit': monthlyLimit,
        'yearMonth': yearMonth,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory Budget.fromMap(Map<String, dynamic> m) => Budget(
        id: (m['id'] as num?)?.toInt() ?? 0,
        categoryName: (m['categoryName'] as String?) ?? '',
        monthlyLimit: (m['monthlyLimit'] as num?)?.toDouble() ?? 0.0,
        yearMonth: (m['yearMonth'] as String?) ?? '',
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class FinanceCategory {
  final int id;
  final String name;
  final String transactionType;
  final int colorHex;
  final int createdAtMillis;

  const FinanceCategory({
    this.id = 0,
    required this.name,
    this.transactionType = 'EXPENSE',
    this.colorHex = 0xFF8B7CFF,
    required this.createdAtMillis,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'name': name,
        'transactionType': transactionType,
        'colorHex': colorHex,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory FinanceCategory.fromMap(Map<String, dynamic> m) => FinanceCategory(
        id: (m['id'] as num?)?.toInt() ?? 0,
        name: (m['name'] as String?) ?? '',
        transactionType: (m['transactionType'] as String?) ?? 'EXPENSE',
        colorHex: (m['colorHex'] as num?)?.toInt() ?? 0xFF8B7CFF,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Habit {
  final int id;
  final String title;
  final String description;
  final String category;
  final int targetDaysPerWeek;
  final int? reminderTimeMinutes;
  final bool isArchived;
  final int createdAtMillis;

  const Habit({
    this.id = 0,
    required this.title,
    this.description = '',
    this.category = 'PERSONAL',
    this.targetDaysPerWeek = 7,
    this.reminderTimeMinutes,
    this.isArchived = false,
    required this.createdAtMillis,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'description': description,
        'category': category,
        'targetDaysPerWeek': targetDaysPerWeek,
        'reminderTimeMinutes': reminderTimeMinutes,
        'isArchived': isArchived ? 1 : 0,
        'createdAtMillis': createdAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'description': description,
        'category': category,
        'targetDaysPerWeek': targetDaysPerWeek,
        'reminderTimeMinutes': reminderTimeMinutes,
        'isArchived': isArchived,
        'createdAtMillis': createdAtMillis,
      };

  factory Habit.fromMap(Map<String, dynamic> m) => Habit(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        description: (m['description'] as String?) ?? '',
        category: (m['category'] as String?) ?? 'PERSONAL',
        targetDaysPerWeek: (m['targetDaysPerWeek'] as num?)?.toInt() ?? 7,
        reminderTimeMinutes: (m['reminderTimeMinutes'] as num?)?.toInt(),
        isArchived: m['isArchived'] == true || m['isArchived'] == 1,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class HabitCompletion {
  final int id;
  final int habitId;
  final int dateEpochDay;
  final int completedAtMillis;

  const HabitCompletion({
    this.id = 0,
    required this.habitId,
    required this.dateEpochDay,
    required this.completedAtMillis,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'habitId': habitId,
        'dateEpochDay': dateEpochDay,
        'completedAtMillis': completedAtMillis,
      };

  Map<String, dynamic> toJson() => toDbMap(includeId: true);

  factory HabitCompletion.fromMap(Map<String, dynamic> m) => HabitCompletion(
        id: (m['id'] as num?)?.toInt() ?? 0,
        habitId: (m['habitId'] as num?)?.toInt() ?? 0,
        dateEpochDay: (m['dateEpochDay'] as num?)?.toInt() ?? 0,
        completedAtMillis: (m['completedAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Idea {
  final int id;
  final String title;
  final String description;
  final String category;
  final String tags;
  final int? goalId;
  final bool isFavorite;
  final int createdAtMillis;
  final int updatedAtMillis;

  const Idea({
    this.id = 0,
    required this.title,
    this.description = '',
    this.category = 'MISCELLANEOUS',
    this.tags = '',
    this.goalId,
    this.isFavorite = false,
    required this.createdAtMillis,
    required this.updatedAtMillis,
  });

  Idea copyWith({
    int? id,
    String? title,
    String? description,
    String? category,
    String? tags,
    int? goalId,
    bool? isFavorite,
    int? createdAtMillis,
    int? updatedAtMillis,
  }) =>
      Idea(
        id: id ?? this.id,
        title: title ?? this.title,
        description: description ?? this.description,
        category: category ?? this.category,
        tags: tags ?? this.tags,
        goalId: goalId ?? this.goalId,
        isFavorite: isFavorite ?? this.isFavorite,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
        updatedAtMillis: updatedAtMillis ?? this.updatedAtMillis,
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'description': description,
        'category': category,
        'tags': tags,
        'goalId': goalId,
        'isFavorite': isFavorite ? 1 : 0,
        'createdAtMillis': createdAtMillis,
        'updatedAtMillis': updatedAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'description': description,
        'category': category,
        'tags': tags,
        'goalId': goalId,
        'isFavorite': isFavorite,
        'createdAtMillis': createdAtMillis,
        'updatedAtMillis': updatedAtMillis,
      };

  factory Idea.fromMap(Map<String, dynamic> m) => Idea(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        description: (m['description'] as String?) ?? '',
        category: (m['category'] as String?) ?? 'MISCELLANEOUS',
        tags: (m['tags'] as String?) ?? '',
        goalId: (m['goalId'] as num?)?.toInt(),
        isFavorite: m['isFavorite'] == true || m['isFavorite'] == 1,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
        updatedAtMillis: (m['updatedAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class NoteItem {
  final int id;
  final String title;
  final String content;
  final int? goalId;
  final bool isPinned;
  final int createdAtMillis;
  final int updatedAtMillis;

  const NoteItem({
    this.id = 0,
    required this.title,
    this.content = '',
    this.goalId,
    this.isPinned = false,
    required this.createdAtMillis,
    required this.updatedAtMillis,
  });

  NoteItem copyWith({
    int? id,
    String? title,
    String? content,
    int? goalId,
    bool? isPinned,
    int? createdAtMillis,
    int? updatedAtMillis,
  }) =>
      NoteItem(
        id: id ?? this.id,
        title: title ?? this.title,
        content: content ?? this.content,
        goalId: goalId ?? this.goalId,
        isPinned: isPinned ?? this.isPinned,
        createdAtMillis: createdAtMillis ?? this.createdAtMillis,
        updatedAtMillis: updatedAtMillis ?? this.updatedAtMillis,
      );

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'title': title,
        'content': content,
        'goalId': goalId,
        'isPinned': isPinned ? 1 : 0,
        'createdAtMillis': createdAtMillis,
        'updatedAtMillis': updatedAtMillis,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'content': content,
        'goalId': goalId,
        'isPinned': isPinned,
        'createdAtMillis': createdAtMillis,
        'updatedAtMillis': updatedAtMillis,
      };

  factory NoteItem.fromMap(Map<String, dynamic> m) => NoteItem(
        id: (m['id'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        content: (m['content'] as String?) ?? '',
        goalId: (m['goalId'] as num?)?.toInt(),
        isPinned: m['isPinned'] == true || m['isPinned'] == 1,
        createdAtMillis: (m['createdAtMillis'] as num?)?.toInt() ?? 0,
        updatedAtMillis: (m['updatedAtMillis'] as num?)?.toInt() ?? 0,
      );
}

class Reminder {
  final int id;
  final String targetType;
  final int targetId;
  final String title;
  final String message;
  final int triggerAtMillis;
  final bool isDailyRecurring;
  final bool isEnabled;

  const Reminder({
    this.id = 0,
    required this.targetType,
    required this.targetId,
    required this.title,
    this.message = '',
    required this.triggerAtMillis,
    this.isDailyRecurring = false,
    this.isEnabled = true,
  });

  Map<String, dynamic> toDbMap({bool includeId = true}) => {
        if (includeId) 'id': id,
        'targetType': targetType,
        'targetId': targetId,
        'title': title,
        'message': message,
        'triggerAtMillis': triggerAtMillis,
        'isDailyRecurring': isDailyRecurring ? 1 : 0,
        'isEnabled': isEnabled ? 1 : 0,
      };

  Map<String, dynamic> toJson() => {
        'id': id,
        'targetType': targetType,
        'targetId': targetId,
        'title': title,
        'message': message,
        'triggerAtMillis': triggerAtMillis,
        'isDailyRecurring': isDailyRecurring,
        'isEnabled': isEnabled,
      };

  factory Reminder.fromMap(Map<String, dynamic> m) => Reminder(
        id: (m['id'] as num?)?.toInt() ?? 0,
        targetType: (m['targetType'] as String?) ?? 'TASK',
        targetId: (m['targetId'] as num?)?.toInt() ?? 0,
        title: (m['title'] as String?) ?? '',
        message: (m['message'] as String?) ?? '',
        triggerAtMillis: (m['triggerAtMillis'] as num?)?.toInt() ?? 0,
        isDailyRecurring: m['isDailyRecurring'] == true || m['isDailyRecurring'] == 1,
        isEnabled: m['isEnabled'] == null ? true : (m['isEnabled'] == true || m['isEnabled'] == 1),
      );
}

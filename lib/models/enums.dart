import 'package:intl/intl.dart';

enum GoalCategory {
  career('Career'),
  learning('Learning'),
  personal('Personal'),
  healthAndFitness('Health & Fitness'),
  finance('Finance'),
  business('Business'),
  other('Other');

  final String displayName;
  const GoalCategory(this.displayName);

  String get storageKey => switch (this) {
        GoalCategory.career => 'CAREER',
        GoalCategory.learning => 'LEARNING',
        GoalCategory.personal => 'PERSONAL',
        GoalCategory.healthAndFitness => 'HEALTH_AND_FITNESS',
        GoalCategory.finance => 'FINANCE',
        GoalCategory.business => 'BUSINESS',
        GoalCategory.other => 'OTHER',
      };

  static GoalCategory fromString(String raw) {
    final norm = raw.trim().toUpperCase().replaceAll(' ', '_').replaceAll('&', 'AND');
    for (final v in GoalCategory.values) {
      if (v.storageKey == norm || v.displayName.toUpperCase() == raw.trim().toUpperCase()) {
        return v;
      }
    }
    return GoalCategory.personal;
  }
}

enum GoalStatus {
  active('Active'),
  upcoming('Upcoming'),
  completed('Completed'),
  archived('Archived');

  final String displayName;
  const GoalStatus(this.displayName);

  String get storageKey => name.toUpperCase();

  static GoalStatus fromString(String raw) {
    final norm = raw.trim().toUpperCase();
    return GoalStatus.values.firstWhere(
      (v) => v.storageKey == norm,
      orElse: () => GoalStatus.active,
    );
  }
}

enum Priority {
  high('High', 3),
  medium('Medium', 2),
  low('Low', 1);

  final String displayName;
  final int weight;
  const Priority(this.displayName, this.weight);

  String get storageKey => name.toUpperCase();

  static Priority fromString(String raw) {
    final norm = raw.trim().toUpperCase();
    return Priority.values.firstWhere(
      (v) => v.storageKey == norm,
      orElse: () => Priority.medium,
    );
  }
}

enum IdeaCategory {
  businessIdeas('Business ideas'),
  technicalIdeas('Technical ideas'),
  personalIdeas('Personal ideas'),
  learning('Learning'),
  projects('Projects'),
  miscellaneous('Miscellaneous');

  final String displayName;
  const IdeaCategory(this.displayName);

  String get storageKey => switch (this) {
        IdeaCategory.businessIdeas => 'BUSINESS_IDEAS',
        IdeaCategory.technicalIdeas => 'TECHNICAL_IDEAS',
        IdeaCategory.personalIdeas => 'PERSONAL_IDEAS',
        IdeaCategory.learning => 'LEARNING',
        IdeaCategory.projects => 'PROJECTS',
        IdeaCategory.miscellaneous => 'MISCELLANEOUS',
      };

  static IdeaCategory fromString(String raw) {
    final norm = raw.trim().toUpperCase().replaceAll(' ', '_');
    return IdeaCategory.values.firstWhere(
      (v) => v.storageKey == norm || v.displayName.toUpperCase() == raw.trim().toUpperCase(),
      orElse: () => IdeaCategory.miscellaneous,
    );
  }
}

enum TransactionType {
  expense('Expense'),
  income('Income'),
  transfer('Transfer');

  final String displayName;
  const TransactionType(this.displayName);

  String get storageKey => name.toUpperCase();

  static TransactionType fromString(String raw) {
    final v = raw.trim().toLowerCase();
    if (v.contains('income') || v.startsWith('(+)')) return TransactionType.income;
    if (v.contains('transfer') || v.startsWith('(*)')) return TransactionType.transfer;
    return TransactionType.expense;
  }
}

enum ExpenseCategory {
  food('Food & Dining'),
  transport('Transport'),
  bills('Bills & Utilities'),
  shopping('Shopping'),
  health('Health'),
  entertainment('Entertainment'),
  education('Education'),
  other('Other');

  final String displayName;
  const ExpenseCategory(this.displayName);

  String get storageKey => name.toUpperCase();

  static ExpenseCategory fromString(String raw) {
    final t = raw.trim();
    final norm = t.toUpperCase().replaceAll(' ', '_').replaceAll('&', 'AND');
    for (final v in ExpenseCategory.values) {
      if (v.storageKey == norm || v.displayName.toLowerCase() == t.toLowerCase()) {
        return v;
      }
    }
    return switch (t.toLowerCase()) {
      'food' || 'dining' || 'groceries' => ExpenseCategory.food,
      'transportation' || 'car/bike' || 'travel' || 'fuel' || 'commute' => ExpenseCategory.transport,
      'bills' || 'utilities' || 'rent' || 'recharge' => ExpenseCategory.bills,
      'medical' || 'healthcare' => ExpenseCategory.health,
      'movies' || 'games' => ExpenseCategory.entertainment,
      'books' || 'courses' => ExpenseCategory.education,
      _ => ExpenseCategory.other,
    };
  }
}

enum PaymentMethod {
  cash('Cash'),
  card('Card'),
  upi('UPI'),
  bankTransfer('Bank Transfer'),
  other('Other');

  final String displayName;
  const PaymentMethod(this.displayName);

  String get storageKey => switch (this) {
        PaymentMethod.cash => 'CASH',
        PaymentMethod.card => 'CARD',
        PaymentMethod.upi => 'UPI',
        PaymentMethod.bankTransfer => 'BANK_TRANSFER',
        PaymentMethod.other => 'OTHER',
      };

  static PaymentMethod fromString(String raw) {
    final norm = raw.trim().toUpperCase().replaceAll(' ', '_');
    return PaymentMethod.values.firstWhere(
      (v) => v.storageKey == norm || v.displayName.toLowerCase() == raw.trim().toLowerCase(),
      orElse: () => PaymentMethod.other,
    );
  }
}

enum ThemeModeOption {
  system('System default'),
  dark('Dark'),
  light('Light');

  final String displayName;
  const ThemeModeOption(this.displayName);

  String get storageKey => name.toUpperCase();

  static ThemeModeOption fromString(String raw) {
    final norm = raw.trim().toUpperCase();
    return ThemeModeOption.values.firstWhere(
      (v) => v.storageKey == norm,
      orElse: () => ThemeModeOption.system,
    );
  }
}

enum WeekStartDay {
  monday('Monday', DateTime.monday),
  sunday('Sunday', DateTime.sunday);

  final String displayName;
  final int weekday;
  const WeekStartDay(this.displayName, this.weekday);

  String get storageKey => name.toUpperCase();

  static WeekStartDay fromString(String raw) {
    return raw.trim().toUpperCase() == 'SUNDAY' ? WeekStartDay.sunday : WeekStartDay.monday;
  }
}

enum DateFormatOption {
  mmmDYyyy('Dec 8, 2026', 'MMM d, yyyy'),
  ddMmYyyy('08/12/2026', 'dd/MM/yyyy'),
  yyyyMmDd('2026-12-08', 'yyyy-MM-dd');

  final String displayName;
  final String pattern;
  const DateFormatOption(this.displayName, this.pattern);

  String get storageKey => switch (this) {
        DateFormatOption.mmmDYyyy => 'MMM_D_YYYY',
        DateFormatOption.ddMmYyyy => 'DD_MM_YYYY',
        DateFormatOption.yyyyMmDd => 'YYYY_MM_DD',
      };

  String format(DateTime date) => DateFormat(pattern).format(date);

  static DateFormatOption fromString(String raw) {
    final norm = raw.trim().toUpperCase();
    return DateFormatOption.values.firstWhere(
      (v) => v.storageKey == norm,
      orElse: () => DateFormatOption.mmmDYyyy,
    );
  }
}

/// Converts a calendar date into Unix epoch days (matching Kotlin LocalDate.toEpochDay()).
int dateToEpochDay(DateTime date) {
  final utc = DateTime.utc(date.year, date.month, date.day);
  return utc.millisecondsSinceEpoch ~/ Duration.millisecondsPerDay;
}

/// Converts Unix epoch days back into a local DateTime at midnight.
DateTime epochDayToDate(int epochDay) {
  final utc = DateTime.fromMillisecondsSinceEpoch(
    epochDay * Duration.millisecondsPerDay,
    isUtc: true,
  );
  return DateTime(utc.year, utc.month, utc.day);
}

int todayEpochDay() => dateToEpochDay(DateTime.now());

String formatTimeMinutes(int? minutes) {
  if (minutes == null) return '';
  final clamped = minutes.clamp(0, 1439);
  final h24 = clamped ~/ 60;
  final m = clamped % 60;
  final period = h24 >= 12 ? 'PM' : 'AM';
  final h12 = h24 == 0 ? 12 : (h24 > 12 ? h24 - 12 : h24);
  return '$h12:${m.toString().padLeft(2, '0')} $period';
}

String yearMonthKey(DateTime date) =>
    '${date.year}-${date.month.toString().padLeft(2, '0')}';

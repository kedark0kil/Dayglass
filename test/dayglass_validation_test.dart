import 'package:dayglass/data/backup_manager.dart';
import 'package:dayglass/data/dayglass_store.dart';
import 'package:dayglass/data/expense_csv_manager.dart';
import 'package:dayglass/models/entities.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('ExpenseCsvManager', () {
    test('neutralizes spreadsheet formula injection prefixes', () {
      expect(ExpenseCsvManager.escapeCsv('=SUM(A1:A2)'), "'=SUM(A1:A2)");
      expect(ExpenseCsvManager.escapeCsv('+cmd|foo'), "'+cmd|foo");
      expect(ExpenseCsvManager.escapeCsv('-100'), "'-100");
      expect(ExpenseCsvManager.escapeCsv('@evil'), "'@evil");
      expect(ExpenseCsvManager.escapeCsv('Groceries, weekly'), '"Groceries, weekly"');
    });

    test('exports and re-imports expenses with timeMinutes preserved', () {
      final sample = [
        Expense(
          id: 1,
          title: 'Lunch',
          amount: 250.5,
          transactionType: 'EXPENSE',
          category: 'Food & Dining',
          dateEpochDay: 20440,
          timeMinutes: 810, // 13:30
          accountName: 'UPI',
          createdAtMillis: 1000,
        ),
      ];
      final csv = ExpenseCsvManager.exportToCsv(sample);
      final parsed = ExpenseCsvManager.parseAndValidateCsv(csv);
      expect(parsed.length, 1);
      expect(parsed.first.title, 'Lunch');
      expect(parsed.first.amount, 250.5);
      expect(parsed.first.timeMinutes, 810);
      expect(parsed.first.dateEpochDay, 20440);
    });

    test('parses HDFC->SBI transfer notation', () {
      const csv = '''
title,amount,type,category,date,account,notes
Transfer savings,5000,Transfer,Transfer,2026-12-18 09:15,HDFC->SBI,Monthly save
''';
      final parsed = ExpenseCsvManager.parseAndValidateCsv(csv);
      expect(parsed.length, 1);
      expect(parsed.first.transactionType, 'TRANSFER');
      expect(parsed.first.accountName, 'HDFC');
      expect(parsed.first.toAccountName, 'SBI');
      expect(parsed.first.timeMinutes, 9 * 60 + 15);
    });
  });

  group('BackupManager validation', () {
    test('rejects duplicate IDs', () {
      const backup = DayglassBackup(
        exportedAtMillis: 1000,
        tasks: [
          TaskItem(id: 1, title: 'A', scheduledDateEpochDay: 100, createdAtMillis: 1),
          TaskItem(id: 1, title: 'B', scheduledDateEpochDay: 100, createdAtMillis: 2),
        ],
      );
      expect(() => BackupManager.validateBackup(backup), throwsFormatException);
    });

    test('rejects out-of-range timeMinutes and non-positive amounts', () {
      const badTime = DayglassBackup(
        exportedAtMillis: 1000,
        expenses: [
          Expense(
            id: 1,
            title: 'Bad',
            amount: 100,
            dateEpochDay: 100,
            timeMinutes: 1500,
            createdAtMillis: 1,
          ),
        ],
      );
      expect(() => BackupManager.validateBackup(badTime), throwsFormatException);

      const badAmount = DayglassBackup(
        exportedAtMillis: 1000,
        expenses: [
          Expense(
            id: 2,
            title: 'Zero',
            amount: 0,
            dateEpochDay: 100,
            createdAtMillis: 1,
          ),
        ],
      );
      expect(() => BackupManager.validateBackup(badAmount), throwsFormatException);
    });
  });

  group('Category grouping', () {
    test('groups expense categories case-insensitively', () {
      final items = [
        Expense(
          id: 1,
          title: 'Coffee',
          amount: 120,
          category: 'Food',
          dateEpochDay: 100,
          createdAtMillis: 1,
        ),
        Expense(
          id: 2,
          title: 'Dinner',
          amount: 380,
          category: 'food ',
          dateEpochDay: 100,
          createdAtMillis: 2,
        ),
      ];
      final summary = DayglassStore.summarizeCategories(items);
      expect(summary.length, 1);
      expect(summary.first.displayName, 'Food');
      expect(summary.first.total, 500);
      expect(summary.first.count, 2);
    });
  });
}

import '../models/entities.dart';
import '../models/enums.dart';

class ExpenseCsvManager {
  static const String header = 'id,title,amount,type,category,date,account,toAccount,notes';

  static String exportToCsv(List<Expense> expenses) {
    final sb = StringBuffer()..writeln(header);
    for (final e in expenses) {
      final date = epochDayToDate(e.dateEpochDay);
      final base = '${date.year.toString().padLeft(4, '0')}-'
          '${date.month.toString().padLeft(2, '0')}-'
          '${date.day.toString().padLeft(2, '0')}';
      final dateStr = e.timeMinutes == null
          ? base
          : '$base ${(e.timeMinutes!.clamp(0, 1439) ~/ 60).toString().padLeft(2, '0')}:'
              '${(e.timeMinutes!.clamp(0, 1439) % 60).toString().padLeft(2, '0')}';
      sb.writeln([
        e.id.toString(),
        escapeCsv(e.title),
        e.amount.toStringAsFixed(2),
        escapeCsv(e.transactionType),
        escapeCsv(e.category),
        dateStr,
        escapeCsv(e.accountName),
        escapeCsv(e.toAccountName),
        escapeCsv(e.notes),
      ].join(','));
    }
    return sb.toString();
  }

  /// Escapes CSV cells and neutralizes spreadsheet formula injection prefixes.
  static String escapeCsv(String value) {
    const formulaPrefixes = {'=', '+', '-', '@', '\t', '\r'};
    final neutralized =
        value.isNotEmpty && formulaPrefixes.contains(value[0]) ? "'$value" : value;
    final needsQuotes = neutralized.contains(',') ||
        neutralized.contains('"') ||
        neutralized.contains('\n') ||
        neutralized.contains('\r');
    return needsQuotes ? '"${neutralized.replaceAll('"', '""')}"' : neutralized;
  }

  static List<Expense> parseAndValidateCsv(String rawCsv) {
    final cleaned = rawCsv.replaceFirst('\uFEFF', '').trim();
    if (cleaned.isEmpty) {
      throw const FormatException('CSV file is empty.');
    }

    final rows = parseCsvRows(cleaned);
    if (rows.isEmpty) {
      throw const FormatException('CSV file contains no rows.');
    }

    final firstRow = rows.first.map((c) => c.trim().toLowerCase()).toList();
    final hasHeader = firstRow.contains('amount') ||
        firstRow.contains('title') ||
        firstRow.contains('time') ||
        firstRow.contains('date');

    final dataRows = hasHeader ? rows.sublist(1) : rows;
    if (dataRows.isEmpty) {
      throw const FormatException('CSV file contains no expense entries.');
    }

    final colIndex = <String, int>{};
    if (hasHeader) {
      for (var i = 0; i < firstRow.length; i++) {
        colIndex[firstRow[i]] = i;
      }
    }

    final now = DateTime.now().millisecondsSinceEpoch;
    final parsed = <Expense>[];

    for (var idx = 0; idx < dataRows.length; idx++) {
      final cols = dataRows[idx];
      if (cols.every((c) => c.trim().isEmpty)) continue;
      final lineNum = hasHeader ? idx + 2 : idx + 1;

      String getCol(String key) {
        final i = colIndex[key];
        if (i == null || i < 0 || i >= cols.length) return '';
        return cols[i].trim();
      }

      String rawTitle;
      String amountStr;
      String typeStr;
      String categoryStr;
      String dateStr;
      String accountStr;
      String toAccountCol;
      String rawNotes;

      if (hasHeader) {
        rawTitle = getCol('title');
        amountStr = getCol('amount');
        typeStr = getCol('type');
        categoryStr = getCol('category');
        dateStr = getCol('date').isNotEmpty ? getCol('date') : getCol('time');
        accountStr = getCol('account').isNotEmpty
            ? getCol('account')
            : (getCol('paymentmethod').isNotEmpty
                ? getCol('paymentmethod')
                : getCol('payment_method'));
        toAccountCol = getCol('toaccount').isNotEmpty
            ? getCol('toaccount')
            : getCol('to_account');
        rawNotes = getCol('notes');
      } else {
        final offset = (cols.length >= 7 && int.tryParse(cols[0].trim()) != null) ? 1 : 0;
        String at(int i) => i < cols.length ? cols[i].trim() : '';
        rawTitle = at(offset);
        amountStr = at(offset + 1);
        typeStr = '';
        categoryStr = at(offset + 2);
        dateStr = at(offset + 3);
        accountStr = at(offset + 4);
        toAccountCol = '';
        rawNotes = at(offset + 5);
      }

      final sanitizedAmount = amountStr
          .replaceAll(',', '')
          .replaceAll('₹', '')
          .replaceAll('\$', '')
          .replaceAll('€', '')
          .replaceAll('£', '')
          .trim();
      final amount = double.tryParse(sanitizedAmount);
      if (amount == null || !amount.isFinite || amount <= 0) {
        throw FormatException("Row $lineNum: invalid amount '$amountStr'.");
      }

      final dtResult = _parseFlexibleDateTime(dateStr);
      if (dtResult == null) {
        throw FormatException(
          "Row $lineNum: invalid date '$dateStr' (expected YYYY-MM-DD or YYYY-MM-DD HH:mm).",
        );
      }

      if (hasHeader && colIndex.containsKey('title') && rawTitle.isEmpty) {
        throw FormatException('Row $lineNum: title cannot be blank.');
      }

      final txType =
          typeStr.isEmpty ? TransactionType.expense : TransactionType.fromString(typeStr);
      final cleanCat = categoryStr.replaceAll('-', '').trim();
      final preservedCategory = cleanCat.isNotEmpty
          ? cleanCat
          : (txType == TransactionType.transfer ? 'Transfer' : 'Other');

      String sourceAccount;
      String destAccount;
      if (accountStr.contains('->')) {
        final parts = accountStr.split('->');
        sourceAccount = parts.first.trim().isEmpty ? 'Cash' : parts.first.trim();
        destAccount = parts.length > 1 ? parts.sublist(1).join('->').trim() : '';
      } else {
        sourceAccount = accountStr.isEmpty ? 'Cash' : accountStr;
        destAccount = toAccountCol;
      }

      final payment = _mapPaymentMethod(sourceAccount);
      final effectiveTitle = rawTitle.isNotEmpty
          ? rawTitle
          : (rawNotes.isNotEmpty
              ? rawNotes
              : (cleanCat.isNotEmpty
                  ? preservedCategory
                  : (txType == TransactionType.transfer && destAccount.isNotEmpty
                      ? '$sourceAccount → $destAccount'
                      : '${txType.displayName} ($sourceAccount)')));

      parsed.add(Expense(
        id: 0,
        title: effectiveTitle,
        amount: amount,
        transactionType: txType.storageKey,
        category: preservedCategory,
        dateEpochDay: dateToEpochDay(dtResult.$1),
        timeMinutes: dtResult.$2,
        paymentMethod: payment.storageKey,
        accountName: sourceAccount,
        toAccountName: destAccount,
        notes: rawNotes,
        createdAtMillis: now + idx,
      ));
    }

    if (parsed.isEmpty) {
      throw const FormatException('No valid expense rows found in CSV.');
    }
    return parsed;
  }

  static (DateTime, int?)? _parseFlexibleDateTime(String raw) {
    final t = raw.trim();
    if (t.isEmpty) return (DateTime.now(), null);

    // ISO date or date+time: YYYY-MM-DD[ HH:mm[:ss]]
    final isoMatch = RegExp(
      r'^(\d{4})-(\d{1,2})-(\d{1,2})(?:[ T](\d{1,2}):(\d{2})(?::\d{2})?)?$',
    ).firstMatch(t);
    if (isoMatch != null) {
      final y = int.parse(isoMatch.group(1)!);
      final m = int.parse(isoMatch.group(2)!);
      final d = int.parse(isoMatch.group(3)!);
      final h = isoMatch.group(4) != null ? int.parse(isoMatch.group(4)!) : null;
      final min = isoMatch.group(5) != null ? int.parse(isoMatch.group(5)!) : null;
      if (m >= 1 && m <= 12 && d >= 1 && d <= 31) {
        final mins = (h != null && min != null && h >= 0 && h <= 23 && min >= 0 && min <= 59)
            ? h * 60 + min
            : null;
        return (DateTime(y, m, d), mins);
      }
    }

    // DD/MM/YYYY[ HH:mm]
    final dmyMatch = RegExp(
      r'^(\d{1,2})[/-](\d{1,2})[/-](\d{4})(?:\s+(\d{1,2}):(\d{2}))?$',
    ).firstMatch(t);
    if (dmyMatch != null) {
      final a = int.parse(dmyMatch.group(1)!);
      final b = int.parse(dmyMatch.group(2)!);
      final y = int.parse(dmyMatch.group(3)!);
      final day = a > 12 ? a : a;
      final month = a > 12 ? b : b;
      final h = dmyMatch.group(4) != null ? int.parse(dmyMatch.group(4)!) : null;
      final min = dmyMatch.group(5) != null ? int.parse(dmyMatch.group(5)!) : null;
      if (month >= 1 && month <= 12 && day >= 1 && day <= 31) {
        final mins = (h != null && min != null && h >= 0 && h <= 23 && min >= 0 && min <= 59)
            ? h * 60 + min
            : null;
        return (DateTime(y, month, day), mins);
      }
    }

    return null;
  }

  static PaymentMethod _mapPaymentMethod(String raw) {
    final t = raw.trim().toLowerCase();
    if (t.isEmpty) return PaymentMethod.card;
    if (t == 'cash') return PaymentMethod.cash;
    if (t.contains('upi')) return PaymentMethod.upi;
    if (t == 'hdfc' || t == 'sbi' || t == 'icici' || t.contains('bank')) {
      return PaymentMethod.bankTransfer;
    }
    return PaymentMethod.fromString(raw);
  }

  static List<List<String>> parseCsvRows(String input) {
    final rows = <List<String>>[];
    var currentRow = <String>[];
    final currentField = StringBuffer();
    var inQuotes = false;

    for (var i = 0; i < input.length; i++) {
      final ch = input[i];
      if (inQuotes) {
        if (ch == '"') {
          if (i + 1 < input.length && input[i + 1] == '"') {
            currentField.write('"');
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          currentField.write(ch);
        }
      } else {
        if (ch == '"') {
          inQuotes = true;
        } else if (ch == ',') {
          currentRow.add(currentField.toString());
          currentField.clear();
        } else if (ch == '\r') {
          if (i + 1 < input.length && input[i + 1] == '\n') i++;
          currentRow.add(currentField.toString());
          currentField.clear();
          rows.add(currentRow);
          currentRow = <String>[];
        } else if (ch == '\n') {
          currentRow.add(currentField.toString());
          currentField.clear();
          rows.add(currentRow);
          currentRow = <String>[];
        } else {
          currentField.write(ch);
        }
      }
    }
    if (currentField.isNotEmpty || currentRow.isNotEmpty) {
      currentRow.add(currentField.toString());
      rows.add(currentRow);
    }
    return rows;
  }
}

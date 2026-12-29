import 'package:material_ui/material_ui.dart';
import 'package:intl/intl.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class ExpensesScreen extends StatefulWidget {
  final DayglassStore store;
  const ExpensesScreen({super.key, required this.store});

  @override
  State<ExpensesScreen> createState() => _ExpensesScreenState();
}

class _ExpensesScreenState extends State<ExpensesScreen> {
  DateTime _selectedMonth = DateTime(DateTime.now().year, DateTime.now().month);
  String _filterType = 'ALL';

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final store = widget.store;
    final ym = yearMonthKey(_selectedMonth);

    final monthItems = store.expenses.where((e) {
      final dt = epochDayToDate(e.dateEpochDay);
      return dt.year == _selectedMonth.year && dt.month == _selectedMonth.month;
    }).toList();

    final totalExpense = monthItems
        .where((e) => e.transactionType == 'EXPENSE')
        .fold<double>(0, (sum, e) => sum + e.amount);
    final totalIncome = monthItems
        .where((e) => e.transactionType == 'INCOME')
        .fold<double>(0, (sum, e) => sum + e.amount);
    final net = totalIncome - totalExpense;

    final categoryTotals = DayglassStore.summarizeCategories(monthItems);
    final filtered = _filterType == 'ALL'
        ? monthItems
        : monthItems.where((e) => e.transactionType == _filterType).toList();

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
      children: [
        NeuCard(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              IconButton(
                icon: Icon(Icons.chevron_left, color: p.textPrimary),
                onPressed: () => setState(() {
                  _selectedMonth =
                      DateTime(_selectedMonth.year, _selectedMonth.month - 1);
                }),
              ),
              Text(
                DateFormat('MMMM yyyy').format(_selectedMonth),
                style: TextStyle(
                    color: p.textPrimary, fontSize: 16, fontWeight: FontWeight.w700),
              ),
              IconButton(
                icon: Icon(Icons.chevron_right, color: p.textPrimary),
                onPressed: () => setState(() {
                  _selectedMonth =
                      DateTime(_selectedMonth.year, _selectedMonth.month + 1);
                }),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Income', style: TextStyle(color: p.textMuted, fontSize: 12)),
                    const SizedBox(height: 4),
                    Text(store.formatMoney(totalIncome),
                        style: TextStyle(
                            color: p.statusSuccess,
                            fontSize: 15,
                            fontWeight: FontWeight.w700)),
                  ],
                ),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Expense', style: TextStyle(color: p.textMuted, fontSize: 12)),
                    const SizedBox(height: 4),
                    Text(store.formatMoney(totalExpense),
                        style: TextStyle(
                            color: p.statusDanger,
                            fontSize: 15,
                            fontWeight: FontWeight.w700)),
                  ],
                ),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Net', style: TextStyle(color: p.textMuted, fontSize: 12)),
                    const SizedBox(height: 4),
                    Text(store.formatMoney(net),
                        style: TextStyle(
                            color: net >= 0 ? p.statusSuccess : p.statusDanger,
                            fontSize: 15,
                            fontWeight: FontWeight.w700)),
                  ],
                ),
              ),
            ),
          ],
        ),
        if (categoryTotals.isNotEmpty) ...[
          NeuSectionHeader(title: 'By Category ($ym)'),
          NeuCard(
            child: Column(
              children: categoryTotals.map((ct) {
                final ratio = totalExpense > 0 ? (ct.total / totalExpense).clamp(0.0, 1.0) : 0.0;
                return Padding(
                  padding: const EdgeInsets.symmetric(vertical: 6),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('${ct.displayName} (${ct.count})',
                              style: TextStyle(
                                  color: p.textPrimary, fontWeight: FontWeight.w600)),
                          Text(store.formatMoney(ct.total),
                              style: TextStyle(
                                  color: p.textSecondary, fontWeight: FontWeight.w600)),
                        ],
                      ),
                      const SizedBox(height: 4),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(6),
                        child: LinearProgressIndicator(
                          value: ratio,
                          minHeight: 7,
                          backgroundColor: p.highlight,
                          valueColor: AlwaysStoppedAnimation<Color>(p.accentPurple),
                        ),
                      ),
                    ],
                  ),
                );
              }).toList(),
            ),
          ),
        ],
        NeuSectionHeader(
          title: 'Transactions (${filtered.length})',
          trailing: '+ Add',
          onTrailingTap: () => showExpenseEditor(context, store),
        ),
        SingleChildScrollView(
          scrollDirection: Axis.horizontal,
          child: Row(
            children: ['ALL', 'EXPENSE', 'INCOME', 'TRANSFER']
                .map((type) => Padding(
                      padding: const EdgeInsets.only(right: 8, bottom: 10),
                      child: NeuPill(
                        label: type == 'ALL'
                            ? 'All'
                            : TransactionType.fromString(type).displayName,
                        selected: _filterType == type,
                        onTap: () => setState(() => _filterType = type),
                      ),
                    ))
                .toList(),
          ),
        ),
        if (filtered.isEmpty)
          NeuCard(
            child: Text(
              'No transactions for this month yet.',
              style: TextStyle(color: p.textMuted, fontSize: 13),
            ),
          )
        else
          ...filtered.map((ex) {
            final color = ex.transactionType == 'INCOME'
                ? p.statusSuccess
                : (ex.transactionType == 'TRANSFER' ? p.accentBlue : p.statusDanger);
            final prefix = ex.transactionType == 'INCOME'
                ? '+'
                : (ex.transactionType == 'EXPENSE' ? '-' : '');
            final subtitleParts = [
              ex.category,
              store.prefs.dateFormat.format(epochDayToDate(ex.dateEpochDay)),
              if (ex.timeMinutes != null) formatTimeMinutes(ex.timeMinutes),
              ex.accountName,
            ];
            return NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              onTap: () => showExpenseEditor(context, store, existing: ex),
              child: Row(
                children: [
                  CircleAvatar(
                    radius: 18,
                    backgroundColor: color.withValues(alpha: 0.14),
                    child: Icon(
                      ex.transactionType == 'INCOME'
                          ? Icons.arrow_downward
                          : (ex.transactionType == 'TRANSFER'
                              ? Icons.swap_horiz
                              : Icons.arrow_upward),
                      color: color,
                      size: 18,
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(ex.title,
                            style: TextStyle(
                                color: p.textPrimary, fontWeight: FontWeight.w600)),
                        Text(subtitleParts.join(' • '),
                            style: TextStyle(color: p.textMuted, fontSize: 12)),
                      ],
                    ),
                  ),
                  Text(
                    '$prefix${store.formatMoney(ex.amount)}',
                    style: TextStyle(color: color, fontWeight: FontWeight.w700),
                  ),
                ],
              ),
            );
          }),
      ],
    );
  }
}

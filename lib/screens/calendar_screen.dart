import 'package:material_ui/material_ui.dart';
import 'package:intl/intl.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class CalendarScreen extends StatefulWidget {
  final DayglassStore store;
  const CalendarScreen({super.key, required this.store});

  @override
  State<CalendarScreen> createState() => _CalendarScreenState();
}

class _CalendarScreenState extends State<CalendarScreen> {
  DateTime _visibleMonth = DateTime(DateTime.now().year, DateTime.now().month);
  int _selectedEpochDay = todayEpochDay();

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final store = widget.store;
    final startSunday = store.prefs.weekStartDay == WeekStartDay.sunday;
    final headers = startSunday
        ? ['S', 'M', 'T', 'W', 'T', 'F', 'S']
        : ['M', 'T', 'W', 'T', 'F', 'S', 'S'];

    final firstOfMonth = DateTime(_visibleMonth.year, _visibleMonth.month, 1);
    final daysInMonth = DateTime(_visibleMonth.year, _visibleMonth.month + 1, 0).day;
    final leadingBlanks = startSunday
        ? firstOfMonth.weekday % 7
        : firstOfMonth.weekday - 1;

    final dayTasks =
        store.tasks.where((t) => t.scheduledDateEpochDay == _selectedEpochDay).toList();
    final dayEvents =
        store.events.where((e) => e.dateEpochDay == _selectedEpochDay).toList();
    final dayExpenses =
        store.expenses.where((e) => e.dateEpochDay == _selectedEpochDay).toList();

    final today = todayEpochDay();

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
      children: [
        NeuCard(
          padding: const EdgeInsets.all(14),
          child: Column(
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  IconButton(
                    icon: Icon(Icons.chevron_left, color: p.textPrimary),
                    onPressed: () => setState(() {
                      _visibleMonth =
                          DateTime(_visibleMonth.year, _visibleMonth.month - 1);
                    }),
                  ),
                  Text(
                    DateFormat('MMMM yyyy').format(_visibleMonth),
                    style: TextStyle(
                      color: p.textPrimary,
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  IconButton(
                    icon: Icon(Icons.chevron_right, color: p.textPrimary),
                    onPressed: () => setState(() {
                      _visibleMonth =
                          DateTime(_visibleMonth.year, _visibleMonth.month + 1);
                    }),
                  ),
                ],
              ),
              const SizedBox(height: 6),
              Row(
                children: headers
                    .map((h) => Expanded(
                          child: Center(
                            child: Text(
                              h,
                              style: TextStyle(
                                color: p.textMuted,
                                fontSize: 12,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                        ))
                    .toList(),
              ),
              const SizedBox(height: 6),
              GridView.builder(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 7,
                  childAspectRatio: 1,
                ),
                itemCount: leadingBlanks + daysInMonth,
                itemBuilder: (ctx, index) {
                  if (index < leadingBlanks) return const SizedBox.shrink();
                  final day = index - leadingBlanks + 1;
                  final dt = DateTime(_visibleMonth.year, _visibleMonth.month, day);
                  final ep = dateToEpochDay(dt);
                  final selected = ep == _selectedEpochDay;
                  final isToday = ep == today;
                  final hasEvent = store.events.any((e) => e.dateEpochDay == ep) ||
                      store.tasks.any((t) => t.scheduledDateEpochDay == ep);

                  return InkWell(
                    onTap: () => setState(() => _selectedEpochDay = ep),
                    borderRadius: BorderRadius.circular(12),
                    child: Container(
                      margin: const EdgeInsets.all(2),
                      decoration: BoxDecoration(
                        color: selected
                            ? p.accentPurple
                            : (isToday ? p.accentPurple.withValues(alpha: 0.16) : null),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Text(
                            '$day',
                            style: TextStyle(
                              color: selected ? Colors.white : p.textPrimary,
                              fontWeight:
                                  selected || isToday ? FontWeight.w700 : FontWeight.w500,
                              fontSize: 13,
                            ),
                          ),
                          if (hasEvent)
                            Container(
                              width: 4,
                              height: 4,
                              margin: const EdgeInsets.only(top: 2),
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: selected ? Colors.white : p.accentTeal,
                              ),
                            ),
                        ],
                      ),
                    ),
                  );
                },
              ),
            ],
          ),
        ),
        NeuSectionHeader(
          title: store.prefs.dateFormat.format(epochDayToDate(_selectedEpochDay)),
          trailing: '+ Event',
          onTrailingTap: () =>
              showEventEditor(context, store, initialDateEpochDay: _selectedEpochDay),
        ),
        if (dayEvents.isEmpty && dayTasks.isEmpty && dayExpenses.isEmpty)
          NeuCard(
            child: Text(
              'Nothing scheduled for this date.',
              style: TextStyle(color: p.textMuted, fontSize: 13),
            ),
          ),
        ...dayEvents.map((ev) => NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              onTap: () => showEventEditor(context, store, existing: ev),
              child: Row(
                children: [
                  Icon(Icons.event, color: p.accentBlue, size: 20),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(ev.title,
                            style: TextStyle(
                                color: p.textPrimary, fontWeight: FontWeight.w600)),
                        if (ev.startTimeMinutes != null)
                          Text(formatTimeMinutes(ev.startTimeMinutes),
                              style: TextStyle(color: p.textSecondary, fontSize: 12)),
                      ],
                    ),
                  ),
                ],
              ),
            )),
        ...dayTasks.map((t) => NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
              onTap: () => showTaskEditor(context, store, existing: t),
              child: Row(
                children: [
                  Checkbox(
                    value: t.isCompleted,
                    onChanged: (_) => store.toggleTask(t),
                  ),
                  Expanded(
                    child: Text(
                      t.title,
                      style: TextStyle(
                        color: t.isCompleted ? p.textMuted : p.textPrimary,
                        decoration: t.isCompleted ? TextDecoration.lineThrough : null,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                ],
              ),
            )),
        ...dayExpenses.map((ex) => NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              onTap: () => showExpenseEditor(context, store, existing: ex),
              child: Row(
                children: [
                  Icon(Icons.receipt_long, color: p.accentTeal, size: 20),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(ex.title,
                        style: TextStyle(
                            color: p.textPrimary, fontWeight: FontWeight.w600)),
                  ),
                  Text(
                    store.formatMoney(ex.amount),
                    style: TextStyle(
                      color: ex.transactionType == 'INCOME'
                          ? p.statusSuccess
                          : p.statusDanger,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
            )),
      ],
    );
  }
}

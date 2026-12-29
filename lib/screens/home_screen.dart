import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class HomeScreen extends StatelessWidget {
  final DayglassStore store;
  final void Function(int tabIndex) onNavigateTab;

  const HomeScreen({
    super.key,
    required this.store,
    required this.onNavigateTab,
  });

  String _greeting() {
    final h = DateTime.now().hour;
    if (h < 12) return 'Good morning';
    if (h < 17) return 'Good afternoon';
    return 'Good evening';
  }

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final today = todayEpochDay();
    final todayTasks = store.tasks.where((t) => t.scheduledDateEpochDay == today).toList();
    final doneTasks = todayTasks.where((t) => t.isCompleted).length;
    final overdueTasks = store.tasks
        .where((t) => !t.isCompleted && t.scheduledDateEpochDay < today)
        .toList();
    final todayEvents = store.events.where((e) => e.dateEpochDay == today).toList();
    final todayExpenses = store.expenses
        .where((e) => e.dateEpochDay == today && e.transactionType == 'EXPENSE')
        .toList();
    final todaySpent = todayExpenses.fold<double>(0, (sum, e) => sum + e.amount);
    final activeHabits = store.habits.where((h) => !h.isArchived).toList();
    final habitsDoneToday =
        activeHabits.where((h) => store.isHabitDone(h.id, today)).length;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
      children: [
        Text(
          _greeting(),
          style: TextStyle(color: p.textSecondary, fontSize: 14, fontWeight: FontWeight.w500),
        ),
        const SizedBox(height: 2),
        Text(
          store.prefs.dateFormat.format(DateTime.now()),
          style: TextStyle(color: p.textPrimary, fontSize: 22, fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 16),
        Row(
          children: [
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(14),
                onTap: () => onNavigateTab(1),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(Icons.check_circle_outline, color: p.accentPurple, size: 20),
                    const SizedBox(height: 8),
                    Text(
                      '$doneTasks/${todayTasks.length}',
                      style: TextStyle(
                        color: p.textPrimary,
                        fontSize: 20,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text('Tasks done', style: TextStyle(color: p.textMuted, fontSize: 12)),
                  ],
                ),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(14),
                onTap: () => onNavigateTab(2),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(Icons.account_balance_wallet_outlined, color: p.accentTeal, size: 20),
                    const SizedBox(height: 8),
                    Text(
                      store.formatMoney(todaySpent),
                      style: TextStyle(
                        color: p.textPrimary,
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                      ),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                    Text('Spent today', style: TextStyle(color: p.textMuted, fontSize: 12)),
                  ],
                ),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: NeuCard(
                padding: const EdgeInsets.all(14),
                onTap: () => onNavigateTab(3),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(Icons.repeat, color: p.statusSuccess, size: 20),
                    const SizedBox(height: 8),
                    Text(
                      '$habitsDoneToday/${activeHabits.length}',
                      style: TextStyle(
                        color: p.textPrimary,
                        fontSize: 20,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text('Habits', style: TextStyle(color: p.textMuted, fontSize: 12)),
                  ],
                ),
              ),
            ),
          ],
        ),
        if (overdueTasks.isNotEmpty) ...[
          NeuSectionHeader(title: 'Overdue (${overdueTasks.length})'),
          ...overdueTasks.map(
            (t) => NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
              onTap: () => showTaskEditor(context, store, existing: t),
              child: Row(
                children: [
                  Checkbox(
                    value: t.isCompleted,
                    onChanged: (_) => store.toggleTask(t),
                    activeColor: p.statusDanger,
                  ),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(t.title,
                            style: TextStyle(
                                color: p.textPrimary, fontWeight: FontWeight.w600)),
                        Text(
                          store.prefs.dateFormat.format(epochDayToDate(t.scheduledDateEpochDay)),
                          style: TextStyle(color: p.statusDanger, fontSize: 12),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
        NeuSectionHeader(
          title: "Today's Tasks",
          trailing: '+ Add',
          onTrailingTap: () => showTaskEditor(context, store, initialDateEpochDay: today),
        ),
        if (todayTasks.isEmpty)
          NeuCard(
            padding: const EdgeInsets.all(16),
            child: Text(
              'No tasks scheduled for today. Tap + Add to plan your day.',
              style: TextStyle(color: p.textMuted, fontSize: 13),
            ),
          )
        else
          ...todayTasks.map(
            (t) => NeuCard(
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
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          t.title,
                          style: TextStyle(
                            color: t.isCompleted ? p.textMuted : p.textPrimary,
                            fontWeight: FontWeight.w600,
                            decoration: t.isCompleted ? TextDecoration.lineThrough : null,
                          ),
                        ),
                        if (t.scheduledTimeMinutes != null)
                          Text(
                            formatTimeMinutes(t.scheduledTimeMinutes),
                            style: TextStyle(color: p.accentPurple, fontSize: 12),
                          ),
                      ],
                    ),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                    decoration: BoxDecoration(
                      color: (t.priority == 'HIGH'
                              ? p.statusDanger
                              : t.priority == 'LOW'
                                  ? p.statusSuccess
                                  : p.statusWarning)
                          .withValues(alpha: 0.16),
                      borderRadius: BorderRadius.circular(10),
                    ),
                    child: Text(
                      Priority.fromString(t.priority).displayName,
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w600,
                        color: t.priority == 'HIGH'
                            ? p.statusDanger
                            : t.priority == 'LOW'
                                ? p.statusSuccess
                                : p.statusWarning,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        if (todayEvents.isNotEmpty) ...[
          NeuSectionHeader(title: "Today's Events"),
          ...todayEvents.map(
            (ev) => NeuCard(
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
                        if (ev.startTimeMinutes != null || ev.location.isNotEmpty)
                          Text(
                            [
                              if (ev.startTimeMinutes != null)
                                formatTimeMinutes(ev.startTimeMinutes),
                              if (ev.location.isNotEmpty) ev.location,
                            ].join(' • '),
                            style: TextStyle(color: p.textSecondary, fontSize: 12),
                          ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
        if (activeHabits.isNotEmpty) ...[
          NeuSectionHeader(title: 'Daily Habits'),
          ...activeHabits.map((h) {
            final done = store.isHabitDone(h.id, today);
            final streak = store.habitStreak(h.id);
            return NeuCard(
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              onTap: () => store.toggleHabit(h.id, today),
              child: Row(
                children: [
                  Icon(
                    done ? Icons.check_circle : Icons.radio_button_unchecked,
                    color: done ? p.statusSuccess : p.textMuted,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      h.title,
                      style: TextStyle(
                        color: p.textPrimary,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  if (streak > 0)
                    Text(
                      '$streak d streak',
                      style: TextStyle(
                          color: p.statusWarning,
                          fontSize: 12,
                          fontWeight: FontWeight.w600),
                    ),
                ],
              ),
            );
          }),
        ],
      ],
    );
  }
}

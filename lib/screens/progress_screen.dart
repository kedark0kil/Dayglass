import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/neumorphic_widgets.dart';

class ProgressScreen extends StatelessWidget {
  final DayglassStore store;
  const ProgressScreen({super.key, required this.store});

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final totalTasks = store.tasks.length;
    final doneTasks = store.tasks.where((t) => t.isCompleted).length;
    final taskPct = totalTasks == 0 ? 0.0 : doneTasks / totalTasks;

    final completedGoals = store.goals.where((g) => g.progressPercent == 100).length;
    final avgGoal = store.goals.isEmpty
        ? 0.0
        : store.goals.fold<int>(0, (s, g) => s + g.progressPercent) /
            store.goals.length /
            100;

    final today = todayEpochDay();
    final weekStart = today - 6;
    final checkInsThisWeek = store.habitCompletions
        .where((hc) => hc.dateEpochDay >= weekStart && hc.dateEpochDay <= today)
        .length;

    return Scaffold(
      appBar: AppBar(title: const Text('Progress')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          NeuCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Task Completion',
                    style: TextStyle(color: p.textSecondary, fontWeight: FontWeight.w600)),
                const SizedBox(height: 6),
                Text('$doneTasks / $totalTasks completed (${(taskPct * 100).round()}%)',
                    style: TextStyle(
                        color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700)),
                const SizedBox(height: 10),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(
                    value: taskPct,
                    minHeight: 9,
                    backgroundColor: p.highlight,
                    valueColor: AlwaysStoppedAnimation<Color>(p.accentPurple),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          NeuCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Goals Overview',
                    style: TextStyle(color: p.textSecondary, fontWeight: FontWeight.w600)),
                const SizedBox(height: 6),
                Text(
                  '$completedGoals / ${store.goals.length} goals finished • Avg ${(avgGoal * 100).round()}%',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 16, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 10),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(
                    value: avgGoal,
                    minHeight: 9,
                    backgroundColor: p.highlight,
                    valueColor: AlwaysStoppedAnimation<Color>(p.statusSuccess),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          NeuCard(
            child: Row(
              children: [
                Icon(Icons.local_fire_department, color: p.statusWarning, size: 28),
                const SizedBox(width: 12),
                Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('$checkInsThisWeek check-ins',
                        style: TextStyle(
                            color: p.textPrimary,
                            fontSize: 18,
                            fontWeight: FontWeight.w700)),
                    Text('Habit completions in the last 7 days',
                        style: TextStyle(color: p.textMuted, fontSize: 12)),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../models/entities.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class GoalsScreen extends StatefulWidget {
  final DayglassStore store;
  const GoalsScreen({super.key, required this.store});

  @override
  State<GoalsScreen> createState() => _GoalsScreenState();
}

class _GoalsScreenState extends State<GoalsScreen> {
  int _tab = 0; // 0 = Goals, 1 = Habits

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final store = widget.store;
    final today = todayEpochDay();

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
      children: [
        Row(
          children: [
            NeuPill(
              label: 'Goals (${store.goals.length})',
              selected: _tab == 0,
              onTap: () => setState(() => _tab = 0),
            ),
            const SizedBox(width: 8),
            NeuPill(
              label: 'Habits (${store.habits.length})',
              selected: _tab == 1,
              onTap: () => setState(() => _tab = 1),
            ),
          ],
        ),
        const SizedBox(height: 12),
        if (_tab == 0) ...[
          NeuSectionHeader(
            title: 'Your Goals',
            trailing: '+ Add',
            onTrailingTap: () => showGoalEditor(context, store),
          ),
          if (store.goals.isEmpty)
            const NeuEmptyState(
              icon: Icons.flag_outlined,
              title: 'No goals yet',
              subtitle: 'Set a goal and break it down into milestones.',
            )
          else
            ...store.goals.map((g) {
              final ms = store.milestones.where((m) => m.goalId == g.id).toList();
              final doneMs = ms.where((m) => m.isCompleted).length;
              return NeuCard(
                margin: const EdgeInsets.only(bottom: 12),
                onTap: () => Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => GoalDetailScreen(store: store, goalId: g.id),
                  ),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Text(
                            g.title,
                            style: TextStyle(
                              color: p.textPrimary,
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ),
                        Text(
                          '${g.progressPercent}%',
                          style: TextStyle(
                            color: p.accentPurple,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 4),
                    Text(
                      '${GoalCategory.fromString(g.category).displayName}'
                      '${ms.isNotEmpty ? ' • $doneMs/${ms.length} milestones' : ''}',
                      style: TextStyle(color: p.textMuted, fontSize: 12),
                    ),
                    const SizedBox(height: 8),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(6),
                      child: LinearProgressIndicator(
                        value: (g.progressPercent / 100).clamp(0.0, 1.0),
                        minHeight: 7,
                        backgroundColor: p.highlight,
                        valueColor: AlwaysStoppedAnimation<Color>(
                          g.progressPercent == 100 ? p.statusSuccess : p.accentPurple,
                        ),
                      ),
                    ),
                  ],
                ),
              );
            }),
        ] else ...[
          NeuSectionHeader(
            title: 'Habits',
            trailing: '+ Add',
            onTrailingTap: () => showHabitEditor(context, store),
          ),
          if (store.habits.isEmpty)
            const NeuEmptyState(
              icon: Icons.repeat,
              title: 'No habits yet',
              subtitle: 'Track daily routines and build streaks offline.',
            )
          else
            ...store.habits.map((h) {
              final done = store.isHabitDone(h.id, today);
              final streak = store.habitStreak(h.id);
              return NeuCard(
                margin: const EdgeInsets.only(bottom: 10),
                onTap: () => showHabitEditor(context, store, existing: h),
                child: Row(
                  children: [
                    IconButton(
                      icon: Icon(
                        done ? Icons.check_circle : Icons.radio_button_unchecked,
                        color: done ? p.statusSuccess : p.textMuted,
                      ),
                      onPressed: () => store.toggleHabit(h.id, today),
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(h.title,
                              style: TextStyle(
                                  color: p.textPrimary, fontWeight: FontWeight.w600)),
                          Text(
                            'Target: ${h.targetDaysPerWeek} days/week'
                            '${streak > 0 ? ' • $streak d streak' : ''}',
                            style: TextStyle(color: p.textMuted, fontSize: 12),
                          ),
                        ],
                      ),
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

class GoalDetailScreen extends StatelessWidget {
  final DayglassStore store;
  final int goalId;

  const GoalDetailScreen({super.key, required this.store, required this.goalId});

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    return AnimatedBuilder(
      animation: store,
      builder: (ctx, _) {
        final goal = store.goals.where((g) => g.id == goalId).firstOrNull;
        if (goal == null) {
          return Scaffold(
            appBar: AppBar(title: const Text('Goal')),
            body: const Center(child: Text('Goal not found.')),
          );
        }
        final ms = store.milestones.where((m) => m.goalId == goal.id).toList();
        return Scaffold(
          appBar: AppBar(
            title: Text(goal.title),
            actions: [
              IconButton(
                icon: const Icon(Icons.edit_outlined),
                onPressed: () => showGoalEditor(context, store, existing: goal),
              ),
            ],
          ),
          body: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              NeuCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(GoalCategory.fromString(goal.category).displayName,
                            style: TextStyle(color: p.textSecondary)),
                        Text('${goal.progressPercent}%',
                            style: TextStyle(
                                color: p.accentPurple,
                                fontSize: 20,
                                fontWeight: FontWeight.w700)),
                      ],
                    ),
                    if (goal.description.isNotEmpty) ...[
                      const SizedBox(height: 8),
                      Text(goal.description, style: TextStyle(color: p.textPrimary)),
                    ],
                    const SizedBox(height: 12),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(8),
                      child: LinearProgressIndicator(
                        value: (goal.progressPercent / 100).clamp(0.0, 1.0),
                        minHeight: 10,
                        backgroundColor: p.highlight,
                      ),
                    ),
                  ],
                ),
              ),
              NeuSectionHeader(
                title: 'Milestones (${ms.length})',
                trailing: '+ Add',
                onTrailingTap: () => _addMilestoneDialog(context, goal),
              ),
              if (ms.isEmpty)
                NeuCard(
                  child: Text('Add milestones to track progress automatically.',
                      style: TextStyle(color: p.textMuted, fontSize: 13)),
                )
              else
                ...ms.map((m) => NeuCard(
                      margin: const EdgeInsets.only(bottom: 10),
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      child: Row(
                        children: [
                          Checkbox(
                            value: m.isCompleted,
                            onChanged: (_) => store.toggleMilestone(m),
                          ),
                          Expanded(
                            child: Text(
                              m.title,
                              style: TextStyle(
                                color: m.isCompleted ? p.textMuted : p.textPrimary,
                                decoration:
                                    m.isCompleted ? TextDecoration.lineThrough : null,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                          ),
                          IconButton(
                            icon: Icon(Icons.close, size: 18, color: p.textMuted),
                            onPressed: () => store.deleteMilestone(m),
                          ),
                        ],
                      ),
                    )),
            ],
          ),
        );
      },
    );
  }

  Future<void> _addMilestoneDialog(BuildContext context, Goal goal) async {
    final ctrl = TextEditingController();
    await showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Add Milestone'),
        content: TextField(
          controller: ctrl,
          textCapitalization: TextCapitalization.sentences,
          decoration: const InputDecoration(labelText: 'Milestone title'),
          autofocus: true,
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          FilledButton(
            onPressed: () async {
              if (ctrl.text.trim().isEmpty) return;
              await store.addMilestone(goal.id, ctrl.text.trim());
              if (!ctx.mounted) return;
              Navigator.pop(ctx);
            },
            child: const Text('Add'),
          ),
        ],
      ),
    );
  }
}

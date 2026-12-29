import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../theme/dayglass_theme.dart';
import 'item_editors.dart';
import 'neumorphic_widgets.dart';

Future<void> showQuickCaptureSheet(BuildContext context, DayglassStore store) async {
  await showModalBottomSheet<void>(
    context: context,
    builder: (ctx) {
      final p = DayglassPalette.of(ctx);
      final actions = [
        (Icons.check_circle_outline, 'Task', p.accentPurple, () => showTaskEditor(context, store)),
        (Icons.account_balance_wallet_outlined, 'Expense', p.accentTeal, () => showExpenseEditor(context, store)),
        (Icons.event_outlined, 'Event', p.accentBlue, () => showEventEditor(context, store)),
        (Icons.flag_outlined, 'Goal', p.statusWarning, () => showGoalEditor(context, store)),
        (Icons.repeat, 'Habit', p.statusSuccess, () => showHabitEditor(context, store)),
        (Icons.lightbulb_outline, 'Idea', p.accentPurple, () => showIdeaEditor(context, store)),
        (Icons.note_alt_outlined, 'Note', p.accentBlue, () => showNoteEditor(context, store)),
      ];

      return Padding(
        padding: const EdgeInsets.fromLTRB(20, 20, 20, 28),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Quick Capture',
              style: TextStyle(
                color: p.textPrimary,
                fontSize: 18,
                fontWeight: FontWeight.w700,
              ),
            ),
            const SizedBox(height: 14),
            Wrap(
              spacing: 12,
              runSpacing: 12,
              children: actions
                  .map(
                    (a) => SizedBox(
                      width: (MediaQuery.of(ctx).size.width - 64) / 3,
                      child: NeuCard(
                        padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 8),
                        borderRadius: 16,
                        onTap: () {
                          Navigator.pop(ctx);
                          a.$4();
                        },
                        child: Column(
                          children: [
                            Icon(a.$1, color: a.$3, size: 24),
                            const SizedBox(height: 6),
                            Text(
                              a.$2,
                              style: TextStyle(
                                color: p.textPrimary,
                                fontSize: 13,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  )
                  .toList(),
            ),
          ],
        ),
      );
    },
  );
}

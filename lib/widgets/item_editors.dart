import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../models/entities.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';

Future<void> showTaskEditor(
  BuildContext context,
  DayglassStore store, {
  TaskItem? existing,
  int? initialDateEpochDay,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final descCtrl = TextEditingController(text: existing?.description ?? '');
  var date = epochDayToDate(
      existing?.scheduledDateEpochDay ?? initialDateEpochDay ?? todayEpochDay());
  int? timeMins = existing?.scheduledTimeMinutes;
  var priority = Priority.fromString(existing?.priority ?? 'MEDIUM');

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  existing == null ? 'New Task' : 'Edit Task',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 14),
                TextField(
                  controller: titleCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Title'),
                  autofocus: existing == null,
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: descCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Notes (optional)'),
                  maxLines: 2,
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    ActionChip(
                      avatar: const Icon(Icons.calendar_today, size: 16),
                      label: Text(store.prefs.dateFormat.format(date)),
                      onPressed: () async {
                        final picked = await showDatePicker(
                          context: ctx,
                          initialDate: date,
                          firstDate: DateTime(2020),
                          lastDate: DateTime(2040),
                        );
                        if (picked != null) setState(() => date = picked);
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.schedule, size: 16),
                      label: Text(timeMins == null ? 'Anytime' : formatTimeMinutes(timeMins)),
                      onPressed: () async {
                        final picked = await showTimePicker(
                          context: ctx,
                          initialTime: timeMins == null
                              ? TimeOfDay.now()
                              : TimeOfDay(hour: timeMins! ~/ 60, minute: timeMins! % 60),
                        );
                        if (picked != null) {
                          setState(() => timeMins = picked.hour * 60 + picked.minute);
                        }
                      },
                    ),
                    if (timeMins != null)
                      ActionChip(
                        label: const Text('Clear time'),
                        onPressed: () => setState(() => timeMins = null),
                      ),
                  ],
                ),
                const SizedBox(height: 12),
                SegmentedButton<Priority>(
                  segments: Priority.values
                      .map((pr) => ButtonSegment(value: pr, label: Text(pr.displayName)))
                      .toList(),
                  selected: {priority},
                  onSelectionChanged: (s) => setState(() => priority = s.first),
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    if (existing != null)
                      IconButton(
                        tooltip: 'Delete task',
                        icon: Icon(Icons.delete_outline, color: p.statusDanger),
                        onPressed: () async {
                          await store.deleteTask(existing.id);
                          if (!ctx.mounted) return;
                          Navigator.pop(ctx);
                        },
                      ),
                    const Spacer(),
                    TextButton(
                        onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                    const SizedBox(width: 8),
                    FilledButton(
                      onPressed: () async {
                        final title = titleCtrl.text.trim();
                        if (title.isEmpty) return;
                        await store.saveTask(TaskItem(
                          id: existing?.id ?? 0,
                          title: title,
                          description: descCtrl.text.trim(),
                          scheduledDateEpochDay: dateToEpochDay(date),
                          scheduledTimeMinutes: timeMins,
                          priority: priority.storageKey,
                          goalId: existing?.goalId,
                          isCompleted: existing?.isCompleted ?? false,
                          sortOrder: existing?.sortOrder ?? 0,
                          createdAtMillis: existing?.createdAtMillis ??
                              DateTime.now().millisecondsSinceEpoch,
                          completedAtMillis: existing?.completedAtMillis,
                        ));
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                      child: const Text('Save'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}

Future<void> showExpenseEditor(
  BuildContext context,
  DayglassStore store, {
  Expense? existing,
  int? initialDateEpochDay,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final amountCtrl = TextEditingController(
      text: existing == null ? '' : existing.amount.toStringAsFixed(2));
  final catCtrl = TextEditingController(text: existing?.category ?? 'Food & Dining');
  final accountCtrl = TextEditingController(text: existing?.accountName ?? 'Cash');
  final toAccountCtrl = TextEditingController(text: existing?.toAccountName ?? '');
  final notesCtrl = TextEditingController(text: existing?.notes ?? '');
  var txType = TransactionType.fromString(existing?.transactionType ?? 'EXPENSE');
  var payment = PaymentMethod.fromString(existing?.paymentMethod ?? 'UPI');
  var date =
      epochDayToDate(existing?.dateEpochDay ?? initialDateEpochDay ?? todayEpochDay());
  int? timeMins = existing?.timeMinutes ??
      (existing == null ? DateTime.now().hour * 60 + DateTime.now().minute : null);
  String? errorMsg;

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  existing == null ? 'New Transaction' : 'Edit Transaction',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 12),
                SegmentedButton<TransactionType>(
                  segments: TransactionType.values
                      .map((t) => ButtonSegment(value: t, label: Text(t.displayName)))
                      .toList(),
                  selected: {txType},
                  onSelectionChanged: (s) => setState(() => txType = s.first),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: titleCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Title'),
                  autofocus: existing == null,
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: amountCtrl,
                  keyboardType: const TextInputType.numberWithOptions(decimal: true),
                  decoration: InputDecoration(
                    labelText: 'Amount (${store.prefs.currencySymbol})',
                    errorText: errorMsg,
                  ),
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: catCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Category'),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: ExpenseCategory.values
                      .map((c) => ChoiceChip(
                            label: Text(c.displayName, style: const TextStyle(fontSize: 12)),
                            selected: catCtrl.text.trim().toLowerCase() ==
                                c.displayName.toLowerCase(),
                            onSelected: (_) => setState(() => catCtrl.text = c.displayName),
                          ))
                      .toList(),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: accountCtrl,
                        textCapitalization: TextCapitalization.sentences,
                        decoration: InputDecoration(
                          labelText: txType == TransactionType.transfer
                              ? 'From Account'
                              : 'Account',
                        ),
                      ),
                    ),
                    if (txType == TransactionType.transfer) ...[
                      const SizedBox(width: 8),
                      Expanded(
                        child: TextField(
                          controller: toAccountCtrl,
                          textCapitalization: TextCapitalization.sentences,
                          decoration: const InputDecoration(labelText: 'To Account'),
                        ),
                      ),
                    ],
                  ],
                ),
                const SizedBox(height: 10),
                DropdownButtonFormField<PaymentMethod>(
                  initialValue: payment,
                  decoration: const InputDecoration(labelText: 'Payment Method'),
                  items: PaymentMethod.values
                      .map((m) => DropdownMenuItem(value: m, child: Text(m.displayName)))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setState(() => payment = v);
                  },
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    ActionChip(
                      avatar: const Icon(Icons.calendar_today, size: 16),
                      label: Text(store.prefs.dateFormat.format(date)),
                      onPressed: () async {
                        final picked = await showDatePicker(
                          context: ctx,
                          initialDate: date,
                          firstDate: DateTime(2020),
                          lastDate: DateTime(2040),
                        );
                        if (picked != null) setState(() => date = picked);
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.schedule, size: 16),
                      label:
                          Text(timeMins == null ? 'No time' : formatTimeMinutes(timeMins)),
                      onPressed: () async {
                        final picked = await showTimePicker(
                          context: ctx,
                          initialTime: timeMins == null
                              ? TimeOfDay.now()
                              : TimeOfDay(hour: timeMins! ~/ 60, minute: timeMins! % 60),
                        );
                        if (picked != null) {
                          setState(() => timeMins = picked.hour * 60 + picked.minute);
                        }
                      },
                    ),
                    if (timeMins != null)
                      ActionChip(
                        label: const Text('Clear time'),
                        onPressed: () => setState(() => timeMins = null),
                      ),
                  ],
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: notesCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Notes (optional)'),
                  maxLines: 2,
                ),
                const SizedBox(height: 14),
                Row(
                  children: [
                    if (existing != null)
                      IconButton(
                        tooltip: 'Delete transaction',
                        icon: Icon(Icons.delete_outline, color: p.statusDanger),
                        onPressed: () async {
                          await store.deleteExpense(existing.id);
                          if (!ctx.mounted) return;
                          Navigator.pop(ctx);
                        },
                      ),
                    const Spacer(),
                    TextButton(
                        onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                    const SizedBox(width: 8),
                    FilledButton(
                      onPressed: () async {
                        final amt = double.tryParse(amountCtrl.text.trim().replaceAll(',', ''));
                        if (amt == null || !amt.isFinite || amt <= 0) {
                          setState(() => errorMsg = 'Enter a valid amount > 0');
                          return;
                        }
                        final title = titleCtrl.text.trim().isEmpty
                            ? catCtrl.text.trim()
                            : titleCtrl.text.trim();
                        await store.saveExpense(Expense(
                          id: existing?.id ?? 0,
                          title: title.isEmpty ? txType.displayName : title,
                          amount: amt,
                          transactionType: txType.storageKey,
                          category:
                              catCtrl.text.trim().isEmpty ? 'Other' : catCtrl.text.trim(),
                          dateEpochDay: dateToEpochDay(date),
                          timeMinutes: timeMins,
                          paymentMethod: payment.storageKey,
                          accountName: accountCtrl.text.trim().isEmpty
                              ? 'Cash'
                              : accountCtrl.text.trim(),
                          toAccountName: toAccountCtrl.text.trim(),
                          notes: notesCtrl.text.trim(),
                          goalId: existing?.goalId,
                          createdAtMillis: existing?.createdAtMillis ??
                              DateTime.now().millisecondsSinceEpoch,
                        ));
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                      child: const Text('Save'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}

Future<void> showEventEditor(
  BuildContext context,
  DayglassStore store, {
  CalendarEvent? existing,
  int? initialDateEpochDay,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final locCtrl = TextEditingController(text: existing?.location ?? '');
  final descCtrl = TextEditingController(text: existing?.description ?? '');
  var date =
      epochDayToDate(existing?.dateEpochDay ?? initialDateEpochDay ?? todayEpochDay());
  int? startMins = existing?.startTimeMinutes;
  int? endMins = existing?.endTimeMinutes;

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  existing == null ? 'New Event' : 'Edit Event',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: titleCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Title'),
                  autofocus: existing == null,
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: locCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Location (optional)'),
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: descCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Description (optional)'),
                  maxLines: 2,
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    ActionChip(
                      avatar: const Icon(Icons.calendar_today, size: 16),
                      label: Text(store.prefs.dateFormat.format(date)),
                      onPressed: () async {
                        final picked = await showDatePicker(
                          context: ctx,
                          initialDate: date,
                          firstDate: DateTime(2020),
                          lastDate: DateTime(2040),
                        );
                        if (picked != null) setState(() => date = picked);
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.schedule, size: 16),
                      label: Text(startMins == null
                          ? 'Start time'
                          : formatTimeMinutes(startMins)),
                      onPressed: () async {
                        final picked = await showTimePicker(
                          context: ctx,
                          initialTime: TimeOfDay.now(),
                        );
                        if (picked != null) {
                          setState(() => startMins = picked.hour * 60 + picked.minute);
                        }
                      },
                    ),
                    ActionChip(
                      avatar: const Icon(Icons.schedule, size: 16),
                      label:
                          Text(endMins == null ? 'End time' : formatTimeMinutes(endMins)),
                      onPressed: () async {
                        final picked = await showTimePicker(
                          context: ctx,
                          initialTime: TimeOfDay.now(),
                        );
                        if (picked != null) {
                          setState(() => endMins = picked.hour * 60 + picked.minute);
                        }
                      },
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                Row(
                  children: [
                    if (existing != null)
                      IconButton(
                        tooltip: 'Delete event',
                        icon: Icon(Icons.delete_outline, color: p.statusDanger),
                        onPressed: () async {
                          await store.deleteEvent(existing.id);
                          if (!ctx.mounted) return;
                          Navigator.pop(ctx);
                        },
                      ),
                    const Spacer(),
                    TextButton(
                        onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                    const SizedBox(width: 8),
                    FilledButton(
                      onPressed: () async {
                        final title = titleCtrl.text.trim();
                        if (title.isEmpty) return;
                        await store.saveEvent(CalendarEvent(
                          id: existing?.id ?? 0,
                          title: title,
                          location: locCtrl.text.trim(),
                          description: descCtrl.text.trim(),
                          dateEpochDay: dateToEpochDay(date),
                          startTimeMinutes: startMins,
                          endTimeMinutes: endMins,
                          createdAtMillis: existing?.createdAtMillis ??
                              DateTime.now().millisecondsSinceEpoch,
                        ));
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                      child: const Text('Save'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}

Future<void> showGoalEditor(
  BuildContext context,
  DayglassStore store, {
  Goal? existing,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final descCtrl = TextEditingController(text: existing?.description ?? '');
  var category = GoalCategory.fromString(existing?.category ?? 'PERSONAL');
  var priority = Priority.fromString(existing?.priority ?? 'MEDIUM');
  var manual = existing?.isManualProgress ?? false;
  var progress = (existing?.progressPercent ?? 0).toDouble();

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  existing == null ? 'New Goal' : 'Edit Goal',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: titleCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Goal title'),
                  autofocus: existing == null,
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: descCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Description (optional)'),
                  maxLines: 2,
                ),
                const SizedBox(height: 10),
                DropdownButtonFormField<GoalCategory>(
                  initialValue: category,
                  decoration: const InputDecoration(labelText: 'Category'),
                  items: GoalCategory.values
                      .map((c) => DropdownMenuItem(value: c, child: Text(c.displayName)))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setState(() => category = v);
                  },
                ),
                const SizedBox(height: 10),
                SegmentedButton<Priority>(
                  segments: Priority.values
                      .map((pr) => ButtonSegment(value: pr, label: Text(pr.displayName)))
                      .toList(),
                  selected: {priority},
                  onSelectionChanged: (s) => setState(() => priority = s.first),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Manual progress'),
                  value: manual,
                  onChanged: (v) => setState(() => manual = v),
                ),
                if (manual)
                  Slider(
                    value: progress,
                    min: 0,
                    max: 100,
                    divisions: 20,
                    label: '${progress.round()}%',
                    onChanged: (v) => setState(() => progress = v),
                  ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    if (existing != null)
                      IconButton(
                        tooltip: 'Delete goal',
                        icon: Icon(Icons.delete_outline, color: p.statusDanger),
                        onPressed: () async {
                          await store.deleteGoal(existing.id);
                          if (!ctx.mounted) return;
                          Navigator.pop(ctx);
                        },
                      ),
                    const Spacer(),
                    TextButton(
                        onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                    const SizedBox(width: 8),
                    FilledButton(
                      onPressed: () async {
                        final title = titleCtrl.text.trim();
                        if (title.isEmpty) return;
                        final pct = manual ? progress.round() : (existing?.progressPercent ?? 0);
                        await store.saveGoal(Goal(
                          id: existing?.id ?? 0,
                          title: title,
                          description: descCtrl.text.trim(),
                          category: category.storageKey,
                          status: pct == 100 ? 'COMPLETED' : (existing?.status ?? 'ACTIVE'),
                          priority: priority.storageKey,
                          startDateEpochDay:
                              existing?.startDateEpochDay ?? todayEpochDay(),
                          targetDateEpochDay: existing?.targetDateEpochDay,
                          progressPercent: pct,
                          isManualProgress: manual,
                          notes: existing?.notes ?? '',
                          createdAtMillis: existing?.createdAtMillis ??
                              DateTime.now().millisecondsSinceEpoch,
                        ));
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                      child: const Text('Save'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}

Future<void> showHabitEditor(
  BuildContext context,
  DayglassStore store, {
  Habit? existing,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final descCtrl = TextEditingController(text: existing?.description ?? '');
  var targetDays = existing?.targetDaysPerWeek ?? 7;

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(
                existing == null ? 'New Habit' : 'Edit Habit',
                style: TextStyle(
                    color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: titleCtrl,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(labelText: 'Habit name'),
                autofocus: existing == null,
              ),
              const SizedBox(height: 10),
              TextField(
                controller: descCtrl,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(labelText: 'Notes (optional)'),
              ),
              const SizedBox(height: 10),
              Text('Target days per week: $targetDays',
                  style: TextStyle(color: p.textSecondary)),
              Slider(
                value: targetDays.toDouble(),
                min: 1,
                max: 7,
                divisions: 6,
                onChanged: (v) => setState(() => targetDays = v.round()),
              ),
              Row(
                children: [
                  if (existing != null)
                    IconButton(
                      tooltip: 'Delete habit',
                      icon: Icon(Icons.delete_outline, color: p.statusDanger),
                      onPressed: () async {
                        await store.deleteHabit(existing.id);
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                    ),
                  const Spacer(),
                  TextButton(
                      onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                  const SizedBox(width: 8),
                  FilledButton(
                    onPressed: () async {
                      final title = titleCtrl.text.trim();
                      if (title.isEmpty) return;
                      await store.saveHabit(Habit(
                        id: existing?.id ?? 0,
                        title: title,
                        description: descCtrl.text.trim(),
                        targetDaysPerWeek: targetDays,
                        createdAtMillis: existing?.createdAtMillis ??
                            DateTime.now().millisecondsSinceEpoch,
                      ));
                      if (!ctx.mounted) return;
                      Navigator.pop(ctx);
                    },
                    child: const Text('Save'),
                  ),
                ],
              ),
            ],
          ),
        );
      },
    ),
  );
}

Future<void> showIdeaEditor(
  BuildContext context,
  DayglassStore store, {
  Idea? existing,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final descCtrl = TextEditingController(text: existing?.description ?? '');
  final tagsCtrl = TextEditingController(text: existing?.tags ?? '');
  var category = IdeaCategory.fromString(existing?.category ?? 'MISCELLANEOUS');

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setState) {
        final p = DayglassPalette.of(ctx);
        return Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
          ),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  existing == null ? 'New Idea' : 'Edit Idea',
                  style: TextStyle(
                      color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: titleCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Title'),
                  autofocus: existing == null,
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: descCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Details'),
                  maxLines: 3,
                ),
                const SizedBox(height: 10),
                DropdownButtonFormField<IdeaCategory>(
                  initialValue: category,
                  decoration: const InputDecoration(labelText: 'Category'),
                  items: IdeaCategory.values
                      .map((c) => DropdownMenuItem(value: c, child: Text(c.displayName)))
                      .toList(),
                  onChanged: (v) {
                    if (v != null) setState(() => category = v);
                  },
                ),
                const SizedBox(height: 10),
                TextField(
                  controller: tagsCtrl,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: const InputDecoration(labelText: 'Tags (comma-separated)'),
                ),
                const SizedBox(height: 14),
                Row(
                  children: [
                    if (existing != null)
                      IconButton(
                        tooltip: 'Delete idea',
                        icon: Icon(Icons.delete_outline, color: p.statusDanger),
                        onPressed: () async {
                          await store.deleteIdea(existing.id);
                          if (!ctx.mounted) return;
                          Navigator.pop(ctx);
                        },
                      ),
                    const Spacer(),
                    TextButton(
                        onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                    const SizedBox(width: 8),
                    FilledButton(
                      onPressed: () async {
                        final title = titleCtrl.text.trim();
                        if (title.isEmpty) return;
                        final now = DateTime.now().millisecondsSinceEpoch;
                        await store.saveIdea(Idea(
                          id: existing?.id ?? 0,
                          title: title,
                          description: descCtrl.text.trim(),
                          category: category.storageKey,
                          tags: tagsCtrl.text.trim(),
                          isFavorite: existing?.isFavorite ?? false,
                          createdAtMillis: existing?.createdAtMillis ?? now,
                          updatedAtMillis: now,
                        ));
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                      child: const Text('Save'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    ),
  );
}

Future<void> showNoteEditor(
  BuildContext context,
  DayglassStore store, {
  NoteItem? existing,
}) async {
  final titleCtrl = TextEditingController(text: existing?.title ?? '');
  final contentCtrl = TextEditingController(text: existing?.content ?? '');

  await showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    builder: (ctx) {
      final p = DayglassPalette.of(ctx);
      return Padding(
        padding: EdgeInsets.only(
          left: 20,
          right: 20,
          top: 20,
          bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
        ),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(
                existing == null ? 'New Note' : 'Edit Note',
                style: TextStyle(
                    color: p.textPrimary, fontSize: 18, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: titleCtrl,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(labelText: 'Title'),
                autofocus: existing == null,
              ),
              const SizedBox(height: 10),
              TextField(
                controller: contentCtrl,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(labelText: 'Content'),
                maxLines: 5,
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  if (existing != null)
                    IconButton(
                      tooltip: 'Delete note',
                      icon: Icon(Icons.delete_outline, color: p.statusDanger),
                      onPressed: () async {
                        await store.deleteNote(existing.id);
                        if (!ctx.mounted) return;
                        Navigator.pop(ctx);
                      },
                    ),
                  const Spacer(),
                  TextButton(
                      onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
                  const SizedBox(width: 8),
                  FilledButton(
                    onPressed: () async {
                      final title = titleCtrl.text.trim();
                      if (title.isEmpty) return;
                      final now = DateTime.now().millisecondsSinceEpoch;
                      await store.saveNote(NoteItem(
                        id: existing?.id ?? 0,
                        title: title,
                        content: contentCtrl.text.trim(),
                        isPinned: existing?.isPinned ?? false,
                        createdAtMillis: existing?.createdAtMillis ?? now,
                        updatedAtMillis: now,
                      ));
                      if (!ctx.mounted) return;
                      Navigator.pop(ctx);
                    },
                    child: const Text('Save'),
                  ),
                ],
              ),
            ],
          ),
        ),
      );
    },
  );
}

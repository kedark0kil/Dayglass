import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class SearchScreen extends StatefulWidget {
  final DayglassStore store;
  const SearchScreen({super.key, required this.store});

  @override
  State<SearchScreen> createState() => _SearchScreenState();
}

class _SearchScreenState extends State<SearchScreen> {
  final _ctrl = TextEditingController();
  String _query = '';

  @override
  void dispose() {
    _ctrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final q = _query.trim().toLowerCase();
    final store = widget.store;

    final tasks = q.isEmpty
        ? []
        : store.tasks
            .where((t) =>
                t.title.toLowerCase().contains(q) ||
                t.description.toLowerCase().contains(q))
            .toList();
    final expenses = q.isEmpty
        ? []
        : store.expenses
            .where((e) =>
                e.title.toLowerCase().contains(q) ||
                e.category.toLowerCase().contains(q) ||
                e.notes.toLowerCase().contains(q))
            .toList();
    final ideas = q.isEmpty
        ? []
        : store.ideas
            .where((i) =>
                i.title.toLowerCase().contains(q) ||
                i.description.toLowerCase().contains(q) ||
                i.tags.toLowerCase().contains(q))
            .toList();
    final notes = q.isEmpty
        ? []
        : store.notes
            .where((n) =>
                n.title.toLowerCase().contains(q) ||
                n.content.toLowerCase().contains(q))
            .toList();
    final goals = q.isEmpty
        ? []
        : store.goals
            .where((g) =>
                g.title.toLowerCase().contains(q) ||
                g.description.toLowerCase().contains(q))
            .toList();

    final hasResults =
        tasks.isNotEmpty || expenses.isNotEmpty || ideas.isNotEmpty || notes.isNotEmpty || goals.isNotEmpty;

    return Scaffold(
      appBar: AppBar(
        title: TextField(
          controller: _ctrl,
          autofocus: true,
          textCapitalization: TextCapitalization.sentences,
          decoration: const InputDecoration(
            hintText: 'Search tasks, expenses, ideas, notes...',
            border: InputBorder.none,
            enabledBorder: InputBorder.none,
            focusedBorder: InputBorder.none,
            filled: false,
          ),
          onChanged: (v) => setState(() => _query = v),
        ),
        actions: [
          if (_query.isNotEmpty)
            IconButton(
              icon: const Icon(Icons.close),
              onPressed: () {
                _ctrl.clear();
                setState(() => _query = '');
              },
            ),
        ],
      ),
      body: q.isEmpty
          ? const NeuEmptyState(
              icon: Icons.search,
              title: 'Search everything offline',
              subtitle: 'All searches run strictly on your device.',
            )
          : !hasResults
              ? NeuEmptyState(
                  icon: Icons.search_off,
                  title: 'No matches for "$_query"',
                  subtitle: 'Try a different keyword.',
                )
              : ListView(
                  padding: const EdgeInsets.all(16),
                  children: [
                    if (tasks.isNotEmpty) ...[
                      NeuSectionHeader(title: 'Tasks (${tasks.length})'),
                      ...tasks.map((t) => NeuCard(
                            margin: const EdgeInsets.only(bottom: 8),
                            onTap: () => showTaskEditor(context, store, existing: t),
                            child: Text(t.title,
                                style: TextStyle(
                                    color: p.textPrimary, fontWeight: FontWeight.w600)),
                          )),
                    ],
                    if (expenses.isNotEmpty) ...[
                      NeuSectionHeader(title: 'Expenses (${expenses.length})'),
                      ...expenses.map((e) => NeuCard(
                            margin: const EdgeInsets.only(bottom: 8),
                            onTap: () => showExpenseEditor(context, store, existing: e),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Expanded(
                                  child: Text(e.title,
                                      style: TextStyle(
                                          color: p.textPrimary,
                                          fontWeight: FontWeight.w600)),
                                ),
                                Text(store.formatMoney(e.amount),
                                    style: TextStyle(
                                        color: p.accentTeal,
                                        fontWeight: FontWeight.w700)),
                              ],
                            ),
                          )),
                    ],
                    if (goals.isNotEmpty) ...[
                      NeuSectionHeader(title: 'Goals (${goals.length})'),
                      ...goals.map((g) => NeuCard(
                            margin: const EdgeInsets.only(bottom: 8),
                            onTap: () => showGoalEditor(context, store, existing: g),
                            child: Text(g.title,
                                style: TextStyle(
                                    color: p.textPrimary, fontWeight: FontWeight.w600)),
                          )),
                    ],
                    if (ideas.isNotEmpty) ...[
                      NeuSectionHeader(title: 'Ideas (${ideas.length})'),
                      ...ideas.map((i) => NeuCard(
                            margin: const EdgeInsets.only(bottom: 8),
                            onTap: () => showIdeaEditor(context, store, existing: i),
                            child: Text(i.title,
                                style: TextStyle(
                                    color: p.textPrimary, fontWeight: FontWeight.w600)),
                          )),
                    ],
                    if (notes.isNotEmpty) ...[
                      NeuSectionHeader(title: 'Notes (${notes.length})'),
                      ...notes.map((n) => NeuCard(
                            margin: const EdgeInsets.only(bottom: 8),
                            onTap: () => showNoteEditor(context, store, existing: n),
                            child: Text(n.title,
                                style: TextStyle(
                                    color: p.textPrimary, fontWeight: FontWeight.w600)),
                          )),
                    ],
                  ],
                ),
    );
  }
}

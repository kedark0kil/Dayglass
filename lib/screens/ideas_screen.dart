import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/item_editors.dart';
import '../widgets/neumorphic_widgets.dart';

class IdeasScreen extends StatefulWidget {
  final DayglassStore store;
  const IdeasScreen({super.key, required this.store});

  @override
  State<IdeasScreen> createState() => _IdeasScreenState();
}

class _IdeasScreenState extends State<IdeasScreen> {
  int _tab = 0; // 0 = Ideas, 1 = Notes

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final store = widget.store;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
      children: [
        Row(
          children: [
            NeuPill(
              label: 'Ideas (${store.ideas.length})',
              selected: _tab == 0,
              onTap: () => setState(() => _tab = 0),
            ),
            const SizedBox(width: 8),
            NeuPill(
              label: 'Notes (${store.notes.length})',
              selected: _tab == 1,
              onTap: () => setState(() => _tab = 1),
            ),
          ],
        ),
        const SizedBox(height: 12),
        if (_tab == 0) ...[
          NeuSectionHeader(
            title: 'Ideas',
            trailing: '+ Add',
            onTrailingTap: () => showIdeaEditor(context, store),
          ),
          if (store.ideas.isEmpty)
            const NeuEmptyState(
              icon: Icons.lightbulb_outline,
              title: 'No ideas yet',
              subtitle: 'Capture thoughts and promote them to tasks anytime.',
            )
          else
            ...store.ideas.map((idea) => NeuCard(
                  margin: const EdgeInsets.only(bottom: 10),
                  onTap: () => showIdeaEditor(context, store, existing: idea),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: Text(
                              idea.title,
                              style: TextStyle(
                                color: p.textPrimary,
                                fontSize: 15,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ),
                          IconButton(
                            tooltip: 'Favorite',
                            icon: Icon(
                              idea.isFavorite ? Icons.star : Icons.star_border,
                              color: idea.isFavorite ? p.statusWarning : p.textMuted,
                              size: 20,
                            ),
                            onPressed: () => store.toggleIdeaFavorite(idea),
                          ),
                          IconButton(
                            tooltip: 'Promote to task',
                            icon: Icon(Icons.add_task, color: p.accentPurple, size: 20),
                            onPressed: () async {
                              await store.promoteIdeaToTask(idea);
                              if (!context.mounted) return;
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                    content: Text('Added "${idea.title}" to today\'s tasks')),
                              );
                            },
                          ),
                        ],
                      ),
                      if (idea.description.isNotEmpty)
                        Text(idea.description,
                            style: TextStyle(color: p.textSecondary, fontSize: 13),
                            maxLines: 3,
                            overflow: TextOverflow.ellipsis),
                      const SizedBox(height: 6),
                      Text(
                        [
                          IdeaCategory.fromString(idea.category).displayName,
                          if (idea.tags.isNotEmpty) idea.tags,
                        ].join(' • '),
                        style: TextStyle(color: p.textMuted, fontSize: 11),
                      ),
                    ],
                  ),
                )),
        ] else ...[
          NeuSectionHeader(
            title: 'Notes',
            trailing: '+ Add',
            onTrailingTap: () => showNoteEditor(context, store),
          ),
          if (store.notes.isEmpty)
            const NeuEmptyState(
              icon: Icons.note_alt_outlined,
              title: 'No notes yet',
              subtitle: 'Write private offline notes stored only on this device.',
            )
          else
            ...store.notes.map((note) => NeuCard(
                  margin: const EdgeInsets.only(bottom: 10),
                  onTap: () => showNoteEditor(context, store, existing: note),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: Text(
                              note.title,
                              style: TextStyle(
                                color: p.textPrimary,
                                fontSize: 15,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ),
                          IconButton(
                            tooltip: 'Pin note',
                            icon: Icon(
                              note.isPinned ? Icons.push_pin : Icons.push_pin_outlined,
                              color: note.isPinned ? p.accentPurple : p.textMuted,
                              size: 18,
                            ),
                            onPressed: () => store.toggleNotePin(note),
                          ),
                        ],
                      ),
                      if (note.content.isNotEmpty)
                        Text(
                          note.content,
                          style: TextStyle(color: p.textSecondary, fontSize: 13),
                          maxLines: 4,
                          overflow: TextOverflow.ellipsis,
                        ),
                    ],
                  ),
                )),
        ],
      ],
    );
  }
}
